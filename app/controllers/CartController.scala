package controllers

import play.api.libs.json.*
import play.api.mvc.*
import repositories.CartRepository
import models.Cart
import java.util.UUID
import javax.inject.*

case class CartRequest(
    item_id: String,
    jumlah: Int
) // DTO case class

@Singleton
class CartController @Inject() (
    cc: ControllerComponents,
    cartRepo: CartRepository
) extends AbstractController(cc) {
  implicit val format: OFormat[CartRequest] = Json.format[CartRequest]

  def getAll: Action[AnyContent] = Action {
    val items = cartRepo.all()
    Ok(Json.toJson(items))
  }

  def getById(id: String): Action[AnyContent] = Action { request =>
    cartRepo.findById(id) match {
      case Some(cart) => Ok(Json.toJson(cart))
      case None       => NotFound(Json.obj("message" -> "Cart not found"))
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[CartRequest] match {
      case JsSuccess(reqData, _) =>
        val data = cartRepo.create(
          reqData.item_id,
          reqData.jumlah
        )
        //        Status(200)(Json.obj("message" -> "Success added"))
        data match
          case Cart(None, _, 0) =>
            BadRequest(Json.obj("message" -> "Failed added"))
          case _ => Created(Json.obj("message" -> "Success added"))
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[CartRequest] match {
      case JsSuccess(reqData, _) =>
        val data = cartRepo.update(
          id,
          reqData.item_id,
          reqData.jumlah
        )
        if (data > 0) {
          Ok(Json.obj("message" -> "Success updated"))
        } else {
          NotFound(Json.obj("message" -> s"Cart id $id tidak di temukan"))
        }
      case JsError(errors) =>
        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
    val deleted = cartRepo.delete(id)
    if (deleted > 0) Ok(Json.obj("message" -> "Success deleted"))
    else NotFound(Json.obj("message" -> "Item not found"))
  }
}
