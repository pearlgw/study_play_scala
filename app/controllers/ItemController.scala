package controllers

import models.Item
import play.api.libs.Files.TemporaryFile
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
    stok: Int,
    picture: Option[String]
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

  def create: Action[MultipartFormData[TemporaryFile]] =
    Action(parse.multipartFormData) { request =>
      // ambil data teks
      val categoryId =
        request.body.dataParts.get("category_id").flatMap(_.headOption)
      val name  = request.body.dataParts.get("name").flatMap(_.headOption)
      val harga =
        request.body.dataParts.get("harga").flatMap(_.headOption.map(_.toInt))
      val stok =
        request.body.dataParts.get("stok").flatMap(_.headOption.map(_.toInt))

      // validasi data wajib
      if (categoryId.isEmpty || name.isEmpty || harga.isEmpty || stok.isEmpty) {
        Res.badRequest(
          "Data tidak lengkap",
          Json.obj(
            "required_fields" -> Seq("category_id", "name", "harga", "stok")
          )
        )
      }

      // ambil file gambar (opsional)
      val maybeImage = request.body.file("picture").map { image =>
        val filename =
          java.util.UUID.randomUUID().toString + "_" + image.filename
        val contentType = image.contentType.getOrElse("")

        val allowedTypes = Seq("image/jpeg", "image/png", "image/jpg")
        if (!allowedTypes.contains(contentType)) {
          Res.badRequest(
            "Format file tidak valid",
            Json.obj("allowed" -> allowedTypes)
          )
        }

        val maxSize  = 2 * 1024 * 1024 // 2MB
        val fileSize = image.ref.path.toFile.length()
        if (fileSize > maxSize) {
          Res.badRequest(
            "Ukuran file terlalu besar (maks 2MB)",
            Json.obj("size_in_bytes" -> fileSize)
          )
        }

        val uploadDir = new java.io.File("public/items")
        if (!uploadDir.exists()) uploadDir.mkdirs()
        val savedFile = new java.io.File(uploadDir, filename)
        image.ref.moveTo(savedFile, replace = true)

        s"/items/$filename" // path yang disimpan ke DB
      }

      val categoryUUID = UUID.fromString(categoryId.get)
      val data         = itemRepo.create(
        Item(
          None,
          category_id = categoryUUID,
          name = name.get,
          harga = harga.get,
          stok = stok.get,
          picture = maybeImage
        )
      )

      Res.success(
        "Berhasil dibuat",
        Json.obj("item_id" -> data.id, "picture" -> maybeImage)
      )
    }

  //  def create: Action[JsValue] = Action(parse.json) { request =>
//    request.body.validate[ItemRequest] match {
//      case JsSuccess(reqData, _) =>
//        val categoryUUID = UUID.fromString(reqData.category_id)
//        val data         = itemRepo.create(
//          Item(
//            None,
//            category_id = categoryUUID,
//            name = reqData.name,
//            harga = reqData.harga,
//            stok = reqData.stok
//          )
//        )
//        //        Status(200)(Json.obj("message" -> "Success added"))
////        Created(Json.obj("message" -> "Success added"))
////        Res.created("Berhasil dibuat", Json.toJson(data))
//        Res.success("Berhasil dibuat", Json.obj("item_id" -> data.id))
//      case JsError(errors) =>
////        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
//        Res.badRequest("Data gagal di buat", JsError.toJson(errors))
//    }
//  }

  def update(id: String): Action[MultipartFormData[TemporaryFile]] =
    Action(parse.multipartFormData) { request =>
      val uuid = Try(UUID.fromString(id)).toOption
      if (uuid.isEmpty) {
        Res.badRequest("Format ID tidak valid", Json.obj("id" -> id))
      }

      // ambil data teks
      val categoryId =
        request.body.dataParts.get("category_id").flatMap(_.headOption)
      val name  = request.body.dataParts.get("name").flatMap(_.headOption)
      val harga =
        request.body.dataParts.get("harga").flatMap(_.headOption.map(_.toInt))
      val stok =
        request.body.dataParts.get("stok").flatMap(_.headOption.map(_.toInt))

      // validasi data wajib
      if (categoryId.isEmpty || name.isEmpty || harga.isEmpty || stok.isEmpty) {
        Res.badRequest(
          "Data tidak lengkap",
          Json.obj(
            "required_fields" -> Seq("category_id", "name", "harga", "stok")
          )
        )
      }

      // ambil file gambar (opsional)
      val maybeImage = request.body.file("picture").map { image =>
        val filename =
          java.util.UUID.randomUUID().toString + "_" + image.filename
        val contentType = image.contentType.getOrElse("")

        val allowedTypes = Seq("image/jpeg", "image/png", "image/jpg")
        if (!allowedTypes.contains(contentType)) {
          Res.badRequest(
            "Format file tidak valid",
            Json.obj("allowed" -> allowedTypes)
          )
        }

        val maxSize  = 2 * 1024 * 1024 // 2MB
        val fileSize = image.ref.path.toFile.length()
        if (fileSize > maxSize) {
          Res.badRequest(
            "Ukuran file terlalu besar (maks 2MB)",
            Json.obj("size_in_bytes" -> fileSize)
          )
        }

        val uploadDir = new java.io.File("public/items")
        if (!uploadDir.exists()) uploadDir.mkdirs()
        val savedFile = new java.io.File(uploadDir, filename)
        image.ref.moveTo(savedFile, replace = true)

        s"/items/$filename" // path yang disimpan ke DB
      }

      val categoryUUID = UUID.fromString(categoryId.get)

      // ambil data lama (untuk jaga kalau tidak upload gambar)
      val oldItem = itemRepo.findById(uuid.get.toString())

      if (oldItem.isEmpty) {
        Res.notFound(s"Item id $id tidak ditemukan")
      }

      val updatedItem = Item(
        id = uuid,
        category_id = categoryUUID,
        name = name.get,
        harga = harga.get,
        stok = stok.get,
        picture = maybeImage.orElse(
          oldItem.get.picture
        ) // kalau tidak upload, pakai yang lama
      )

      val result = itemRepo.update(updatedItem)
      if (result > 0)
        Res.success(
          "Berhasil update",
          Json.obj("item_id" -> id, "picture" -> updatedItem.picture)
        )
      else
        Res.notFound(s"Item id $id tidak ditemukan")
    }

  //  def update(id: String): Action[JsValue] = Action(parse.json) { request =>
////    val uuid = UUID.fromString(id)
//    request.body.validate[ItemRequest] match {
//      case JsSuccess(reqData, _) =>
//        val uuid         = Try(UUID.fromString(id)).toOption
//        val categoryUUID = UUID.fromString(reqData.category_id)
//        val data         = itemRepo.update(
//          Item(
//            id = uuid,
//            category_id = categoryUUID,
//            name = reqData.name,
//            harga = reqData.harga,
//            stok = reqData.stok
//          )
//        )
//        if (data > 0) {
////          Ok(Json.obj("message" -> "Success updated"))
//          Res.success("Berhasil update", Json.obj("item_id" -> id))
//        } else {
//          Res.notFound(s"Item id $id tidak di temukan")
////          NotFound(Json.obj("message" -> s"Item id $id tidak di temukan"))
//        }
//      case JsError(errors) =>
////        BadRequest(Json.obj("message" -> JsError.toJson(errors)))
//        Res.badRequest("Data gagal dibuat", JsError.toJson(errors))
//    }
//  }

  def delete(id: String): Action[AnyContent] = Action {
//    val uuid    = UUID.fromString(id)
    val deleted = itemRepo.delete(id)
//    if (deleted > 0) Ok(Json.obj("message" -> "Success deleted"))
//    else NotFound(Json.obj("message" -> "Item not found"))
    if (deleted > 0) Res.success("Berhasil di hapus", Json.obj("deleted" -> id))
    else Res.notFound("Item tidak di temukan")
  }
}
