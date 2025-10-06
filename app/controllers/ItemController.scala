package controllers

import play.api.libs.json.*
import play.api.mvc.*
import repositories.ItemRepository

import java.util.UUID
import javax.inject.*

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
    Ok(Json.toJson(items))
  }

  def getById(id: String): Action[AnyContent] = Action { request =>
//    val uuid: UUID = UUID.fromString(id)
//    val id         = UUID.fromString(id)

//    val id = UUID.fromString(id)
    itemRepo.findById(id) match {
      case Some(cat) => Ok(Json.toJson(cat))
      case None      => NotFound(Json.obj("message" -> "Item not found"))
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[ItemRequest] match {
      case JsSuccess(reqData, _) =>
        val categoryUUID = UUID.fromString(reqData.category_id)
        val data         = itemRepo.create(
          categoryUUID,
          reqData.name,
          reqData.harga,
          reqData.stok
        )
        //        Status(200)(Json.obj("message" -> "Success added"))
        Created(Json.obj("message" -> "Success added"))
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
//    val uuid = UUID.fromString(id)
    request.body.validate[ItemRequest] match {
      case JsSuccess(reqData, _) =>
        val categoryUUID = UUID.fromString(reqData.category_id)
        val data         = itemRepo.update(
          id,
          categoryUUID,
          reqData.name,
          reqData.harga,
          reqData.stok
        )
        if (data > 0) {
          Ok(Json.obj("message" -> "Success updated"))
        } else {
          NotFound(Json.obj("message" -> s"Item id $id tidak di temukan"))
        }
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
//    val uuid    = UUID.fromString(id)
    val deleted = itemRepo.delete(id)
    if (deleted > 0) Ok(Json.obj("message" -> "Success deleted"))
    else NotFound(Json.obj("message" -> "Item not found"))
  }
}
