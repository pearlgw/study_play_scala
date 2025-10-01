package controllers

import models.Category
import play.api.libs.json.*
import play.api.mvc.*
import repositories.CategoryRepository

import java.util.UUID
import javax.inject.*

case class CategoryRequest(
                            name: String,
                            description: Option[String]
                          ) // DTO case class

object CategoryRequest {
  implicit val format: OFormat[CategoryRequest] =
    Json.format[CategoryRequest] // supaya otomatis dipakai play json
  //  Json.format[CategoryRequest] = auto-generate Reads dan Writes untuk CategoryRequest
  //  OFormat[T] = gabungan dari :
  //    Reads[T] → cara parsing JSON → CategoryRequest.
  //    OWrites[T] → cara mengubah CategoryRequest → JSON.
}

@Singleton
class CategoryController @Inject()(
                                    cc: ControllerComponents,
                                    categoryRepo: CategoryRepository
                                  ) extends AbstractController(cc) {

  implicit val categoryWrites: OWrites[Category] =
    Json
      .writes[Category] // mengubah object scala Category menjadi Json (JsValue)

  def getAll: Action[AnyContent] = Action {
    val categories = categoryRepo.all()
    Ok(Json.toJson(categories))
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
      case Some(cat) => Ok(Json.toJson(cat))
      case None => NotFound(Json.obj("message" -> "Category not found"))
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[CategoryRequest] match {
      case JsSuccess(reqData, _) =>
        val data = categoryRepo.create(reqData.name, reqData.description)
        Status(200)(Json.obj("message" -> "Success added", "data" -> data))
      //        Created(Json.obj("message" -> "Success added"))
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
    val uuid = UUID.fromString(id)
    request.body.validate[CategoryRequest] match {
      case JsSuccess(reqData, _) =>
        val data = categoryRepo.update(uuid, reqData.name, reqData.description)
        if data > 0 then {
          Ok(Json.obj("message" -> "Success updated"))
        } else {
          NotFound(Json.obj("message" -> s"Category id $id tidak di temukan"))
        }
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
    val uuid = UUID.fromString(id)
    val deleted = categoryRepo.delete(uuid)
    if deleted > 0 then Ok(Json.obj("message" -> "Success deleted"))
    else NotFound(Json.obj("message" -> "Category not found"))
  }
}
