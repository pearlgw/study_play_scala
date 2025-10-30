package models

import anorm.*
import anorm.SqlParser.*
import play.api.libs.json.*

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

case class Category(id: Option[UUID], name: String, description: Option[String])
case class CategoryWithDatetime(
    id: Option[UUID],
    name: String,
    description: Option[String],
    created_at: LocalDateTime,
    updated_at: LocalDateTime
)

object Category {
//  val parser: RowParser[Category] = {
//    get[UUID]("category_id") ~
//      get[String]("category_name") ~
//      get[Option[String]]("category_description") map {
//      case id ~ name ~ description => Category(Some(id), name, description)
//    }
//  }
//  implicit val format: OFormat[Category] = Json.format[Category]

  //  val parser: RowParser[Category] = Macro.namedParser[Category]

  // Parser untuk query langsung dari tabel categories
  val parser: RowParser[Category] = {
    get[UUID]("id") ~
      get[String]("name") ~
      get[Option[String]]("description") map { case id ~ name ~ description =>
        Category(Some(id), name, description)
      }
  }

  // Parser untuk query join (pakai alias)
  val joinParser: RowParser[Category] = {
    get[UUID]("category_id") ~
      get[String]("category_name") ~
      get[Option[String]]("category_description") map {
        case id ~ name ~ description => Category(Some(id), name, description)
      }
  }

  implicit val format: OFormat[Category] = Json.format[Category]

//  val parser: RowParser[Category] =
//    Macro.parser[Category]("id", "name", "description")
}

object CategoryWithDatetime {
  val parser: RowParser[CategoryWithDatetime] =
    Macro.parser[CategoryWithDatetime](
      "id",
      "name",
      "description",
      "created_at",
      "updated_at"
    )

  implicit val zonedDateTimeWrites: Writes[LocalDateTime] =
    Writes[LocalDateTime](dt => JsString(dt.format(formatter)))

  implicit val format: OFormat[CategoryWithDatetime] =
    Json.format[CategoryWithDatetime]
  private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
}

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
