package controllers

import models.{Category, CategoryRequest, CategoryWithDatetime}
import play.api.libs.json.*
import play.api.mvc.*
import repositories.CategoryRepository
import utils.{ListResult, ResponseService as Res}

import java.util.UUID
import javax.inject.*
import scala.util.Try

@Singleton
class CategoryController @Inject() (
    cc: ControllerComponents,
    categoryRepo: CategoryRepository
) extends AbstractController(cc) {

  implicit val categoryWrites: OWrites[Category] =
    Json
      .writes[Category] // mengubah object scala Category menjadi Json (JsValue)

//  def getAll: Action[AnyContent] = Action {
//    val categories = categoryRepo.all()
//    Ok(Json.toJson(categories))
//  }

  def getAll(page: Int): Action[AnyContent] = Action { implicit request =>
    println(request.getQueryString("page"))

//    val page =
//      Try(request.getQueryString("page").map(_.toInt).getOrElse(1)).getOrElse(3)
//Try functional
    
    val limit = Try(request.getQueryString("limit").map(_.toInt).getOrElse(12))
      .getOrElse(12)
    val search = request.getQueryString("search")

    val (categories, total) = categoryRepo.all(page, limit, search)
    val total_pages         = Math.ceil(total.toDouble / limit).toInt

    val listResult = ListResult(
      items = categories,
      page = page,
      limit = limit,
      total = total,
      total_pages = total_pages
    )

    Res.successWithPage(
      data = listResult,
      page = page,
      msgTitle = "kategori"
    )

//    Ok(
//      Json.obj(
//        "message" -> "Success get categories",
//        "data"    -> Json.toJson(categories),
//        "meta"    -> Json.obj(
//          "page"        -> page,
//          "limit"       -> limit,
//          "total"       -> total,
//          "total_pages" -> Math.ceil(total.toDouble / limit).toInt
//        )
//      )
//    )
  }

  def getById(id: String): Action[AnyContent] = Action { request =>
    //    kalau pakai qeury param
    //    misal kaya search di postman ?search=, nah setelah itu search nya di ambil di query param lalu di lakukan action
    //    val id = request.getQueryString("")
    //    println(id)

    //    categoryRepo.findById(id) match {
    //      case Some(cat) => Ok(Json.toJson(cat))
    //      case None => NotFound(Json.obj("message" -> "Category not found"))
    //    }

    //    try {
    //      val cat: Category = categoryRepo.findById(id) // pakai .single
    //      Ok(Json.toJson(cat))
    //    } catch {
    //      case _: NoSuchElementException =>
    //        NotFound(Json.obj("message" -> "Category not found"))
    //    }

    //    perbedaan single dan singleOpt adalah
    //    single mengembalikan 1 object langsung, kalau ga ada langsung lempar sqlmappingerror, jadi harus bener bener ada
    //    kalau singleOpt itu mengembalikan Option[T], kalau row tidak ada bisa di handle sendiri None, tidak melempar exception

    //    val s = s"Hello ${id}"
    //
    //    if s == "1" then {
    //      println(s)
    //    }
    //    val uuid: UUID = UUID.fromString(id)

    categoryRepo.findById(id) match {
//      case Some(cat) => Ok(Json.toJson(cat))
//      case Some(cat) =>
//        Ok(
//          Json.obj(
//            "message" -> "Success show categories",
//            "data"    -> Json.toJson(cat)
//          )
//        )
//      case None => NotFound(Json.obj("message" -> "Category not found"))

      case Some(cat) => Res.success("Sukses ambil data tertentu", cat)
      case None      => Res.notFound("Category tidak di temukan")
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[CategoryRequest] match {
      case JsSuccess(reqData, _) =>
        val data =
          categoryRepo.create(Category(None, reqData.name, reqData.description))
//        Status(201)(Json.obj("message" -> "Success added", "data" -> data))
        Res.success("Berhasil dibuat", Json.obj("category_id" -> data.id))

      // Status(200)(Json.obj("message" -> "Success added", "data" -> data))
      // Created(Json.obj("message" -> "Success added"))
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal di buat", JsError.toJson(errors))
    }
  }

  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
//    val uuid = UUID.fromString(id)
    request.body.validate[CategoryRequest] match {
      case JsSuccess(reqData, _) =>
        val uuid = Try(UUID.fromString(id)).toOption
        val data =
          categoryRepo.update(Category(uuid, reqData.name, reqData.description))
        if data > 0 then {
//          Ok(Json.obj("message" -> "Success updated"))
          Res.success("Berhasil update", Json.obj("category_id" -> id))
        } else {
//          NotFound(Json.obj("message" -> s"Category id $id tidak di temukan"))
          Res.notFound(s"Category id $id tidak di temukan")
        }
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal dibuat", JsError.toJson(errors))
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
//    val uuid    = UUID.fromString(id)
    val deleted = categoryRepo.delete(id)
//    if deleted > 0 then Ok(Json.obj("message" -> "Success deleted"))
//    else NotFound(Json.obj("message" -> "Category not found"))
    if (deleted > 0) Res.success("Berhasil di hapus", Json.obj("deleted" -> id))
    else Res.notFound("Item tidak di temukan")
  }
}
