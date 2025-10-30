package controllers

import play.api.libs.json.*
import play.api.mvc.*
import repositories.CartRepository
import utils.ResponseService as Res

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
//    Ok(Json.toJson(items))
    Res.success(s"Berhasil ambil semua data", items)
  }

  def getById(id: String): Action[AnyContent] = Action { request =>
    cartRepo.findById(id) match {
//      case Some(cart) => Ok(Json.toJson(cart))
//      case None       => NotFound(Json.obj("message" -> "Cart not found"))
      case Some(cart) => Res.success("Sukses ambil data tertentu", cart)
      case None       => Res.notFound("Cart tidak di temukan")
    }
  }

  def create: Action[JsValue] = Action(parse.json) { request =>
    request.body.validate[CartRequest] match {
      case JsSuccess(reqData, _) =>
        val data = cartRepo.create(
          reqData.item_id,
          reqData.jumlah
        )

        data.id match {
          case Some(s) => Res.success("Berhasil dibuat", Json.obj("cart_id" -> s))
          case None => Res.badRequest("Data gagal di buat", JsNull)
        }
        //        Status(200)(Json.obj("message" -> "Success added"))
//        Created(Json.obj("message" -> "Success added"))
//        Res.success("Berhasil dibuat", Json.obj("cart_id" -> data.id))
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal di buat", JsError.toJson(errors))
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
//          Ok(Json.obj("message" -> "Success updated"))
          Res.success("Berhasil update", Json.obj("cart_id" -> id))
        } else {
//          NotFound(Json.obj("message" -> s"Cart id $id tidak di temukan"))
          Res.notFound(s"Cart id $id tidak di temukan")
        }
      case JsError(errors) =>
//        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
        Res.badRequest("Data gagal dibuat", JsError.toJson(errors))
    }
  }

  def delete(id: String): Action[AnyContent] = Action {
    val deleted = cartRepo.delete(id)
//    if (deleted > 0) Ok(Json.obj("message" -> "Success deleted"))
//    else NotFound(Json.obj("message" -> "Item not found"))
    if (deleted > 0) Res.success("Berhasil di hapus", Json.obj("deleted" -> id))
    else Res.notFound("Cart tidak di temukan")
  }
}
