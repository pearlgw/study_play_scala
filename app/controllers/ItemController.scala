package controllers

import models.Item
import play.api.libs.json.*
import play.api.mvc.*
import repositories.ItemRepository
import utils.ResponseService as Res

import java.util.UUID
import javax.inject.*
import scala.util.Try

case class ItemRequest(
    category_id: String,
    name: String,
    harga: Int,
    stok: Int
) // DTO case class

@Singleton
class ItemController @Inject() (
    cc: ControllerComponents,
    itemRepo: ItemRepository
) extends AbstractController(cc) {
  implicit val format: OFormat[ItemRequest] = Json.format[ItemRequest]

  def getAll: Action[AnyContent] = Action {
    val items = itemRepo.all()
//    Ok(Json.toJson(items))
    Res.success("Sukses mengambil semua data", items)
  }

  def getById(id: String): Action[AnyContent] = Action { request =>
//    val uuid: UUID = UUID.fromString(id)
//    val id         = UUID.fromString(id)

//    val id = UUID.fromString(id)
    itemRepo.findById(id) match {
//      case Some(cat) => Ok(Json.toJson(cat))
//      case None      => NotFound(Json.obj("message" -> "Item not found"))
      case Some(cat) => Res.success("Sukses ambil data tertentu", cat)
      case None      => Res.notFound("Item tidak di temukan")
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[ItemRequest] match {
      case JsSuccess(reqData, _) =>
        val categoryUUID = UUID.fromString(reqData.category_id)
        val data         = itemRepo.create(
          Item(
            None,
            category_id = categoryUUID,
            name = reqData.name,
            harga = reqData.harga,
            stok = reqData.stok
          )
        )
        //        Status(200)(Json.obj("message" -> "Success added"))
//        Created(Json.obj("message" -> "Success added"))
//        Res.created("Berhasil dibuat", Json.toJson(data))
        Res.success("Berhasil dibuat", Json.obj("item_id" -> data.id))
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal di buat", JsError.toJson(errors).toString())
    }
  }

  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
//    val uuid = UUID.fromString(id)
    request.body.validate[ItemRequest] match {
      case JsSuccess(reqData, _) =>
        val uuid         = Try(UUID.fromString(id)).toOption
        val categoryUUID = UUID.fromString(reqData.category_id)
        val data         = itemRepo.update(
          Item(
            id = uuid,
            category_id = categoryUUID,
            name = reqData.name,
            harga = reqData.harga,
            stok = reqData.stok
          )
        )
        if (data > 0) {
//          Ok(Json.obj("message" -> "Success updated"))
          Res.success("Berhasil update", Json.obj("item_id" -> id))
        } else {
          Res.notFound(s"Item id $id tidak di temukan")
//          NotFound(Json.obj("message" -> s"Item id $id tidak di temukan"))
        }
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal dibuat", JsError.toJson(errors).toString())
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
//    val uuid    = UUID.fromString(id)
    val deleted = itemRepo.delete(id)
//    if (deleted > 0) Ok(Json.obj("message" -> "Success deleted"))
//    else NotFound(Json.obj("message" -> "Item not found"))
    if (deleted > 0) Res.success("Berhasil di hapus", Json.obj("deleted" -> id))
    else Res.notFound("Item tidak di temukan")
  }
}
