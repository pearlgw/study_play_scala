package models

import anorm.*
import anorm.SqlParser.get
import play.api.libs.json.*

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

case class Item(
    id: Option[UUID],
    category_id: UUID,
    name: String,
    harga: Int,
    stok: Int,
    picture: Option[String]
//    id_deleted: Boolean
)

case class ItemWithCategory(
    id: Option[UUID],
    category: Option[Category],
    name: String,
    harga: Int,
    stok: Int,
    picture: Option[String],
    created_at: LocalDateTime,
    updated_at: LocalDateTime
//    is_deleted: Boolean
)

object Item {
//  val parser: RowParser[Item] = {
//    get[UUID]("id") ~
//      get[UUID]("category_id") ~
//      get[String]("name") ~
//      get[Int]("harga") ~
//      get[Int]("stok") ~
//      get[Boolean]("is_deleted") map {
//        case id ~ category_id ~ name ~ harga ~ stok ~ is_deleted =>
//          Item(Some(id), category_id, name, harga, stok, is_deleted)
//      }
//  }
//
//  implicit val format: OFormat[Item] = Json.format[Item]

  implicit val format: OFormat[Item] = Json.format[Item]

  val parser: RowParser[Item] =
    Macro.parser[Item]("id", "category_id", "name", "harga", "stok", "picture")
}

object ItemWithCategory {
  val parser: RowParser[ItemWithCategory] = {
    get[UUID]("item_id") ~
      //      get[UUID]("category_id") ~
      //      get[String]("category_name") ~
      //      get[Option[String]]("category_description") ~
      Category.joinParser.? ~
      get[String]("item_name") ~
      get[Int]("item_harga") ~
      get[Int]("item_stok") ~
      get[Option[String]]("item_picture") ~
      get[LocalDateTime]("item_created_at") ~
      get[LocalDateTime]("item_updated_at") map {
        //      case itemId ~ catId ~ catName ~ catDesc ~ itemName ~ harga ~ stok ~ isDeleted =>
        case itemId ~ category ~ itemName ~ harga ~ stok ~ picture ~ created_at ~ updated_at =>
          ItemWithCategory(
            Some(itemId),
            category,
            //          Category(Some(catId), catName, catDesc),
            itemName,
            harga,
            stok,
            picture,
            created_at,
            updated_at
          )
      }
  }

//  implicit val writes: OWrites[ItemWithCategory] =
//    Json.writes[ItemWithCategory].transform { js =>
//      js.as[JsObject] + ("picture" -> (js \ "picture").getOrElse(JsNull))
//    }
//  implicit val reads: Reads[ItemWithCategory] = Json.reads[ItemWithCategory]

  implicit val zonedDateTimeWrites: Writes[LocalDateTime] =
    Writes[LocalDateTime](dt => JsString(dt.format(formatter)))

  implicit val formatCategory: OFormat[Category] = Json.format[Category]
  implicit val format: OFormat[ItemWithCategory] = Json.format[ItemWithCategory]
  private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  implicit val config: JsonConfiguration =
    JsonConfiguration(optionHandlers = OptionHandlers.WritesNull)
//    mengatasi jika fieldnya null dan ada yang isi
}
