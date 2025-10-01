package models

import anorm.*
import anorm.SqlParser.get
import play.api.libs.json.{Json, OFormat}

import java.util.UUID

case class Item(id: Option[UUID], category_id: UUID, name: String, harga: Int, stok: Int, id_deleted: Boolean)

case class ItemWithCategory(id: Option[UUID], category: Option[Category], name: String, harga: Int, stok: Int, is_deleted: Boolean)

object Item {
  val parser: RowParser[Item] = {
    get[UUID]("id") ~
      get[UUID]("category_id") ~
      get[String]("name") ~
      get[Int]("harga") ~
      get[Int]("stok") ~
      get[Boolean]("is_deleted") map {
      case id ~ category_id ~ name ~ harga ~ stok ~ is_deleted => Item(Some(id), category_id, name, harga, stok, is_deleted)
    }
  }

  implicit val format: OFormat[Item] = Json.format[Item]
}

object ItemWithCategory {
  //  implicit val formatCategory: OFormat[Category] = Json.format[Category]

  import Category.format

  implicit val format: OFormat[ItemWithCategory] = Json.format[ItemWithCategory]

  val parser: RowParser[ItemWithCategory] = {
    get[UUID]("item_id") ~
      //      get[UUID]("category_id") ~
      //      get[String]("category_name") ~
      //      get[Option[String]]("category_description") ~
      Category.parser.? ~
      get[String]("item_name") ~
      get[Int]("item_harga") ~
      get[Int]("item_stok") ~
      get[Boolean]("item_is_deleted") map {
      //      case itemId ~ catId ~ catName ~ catDesc ~ itemName ~ harga ~ stok ~ isDeleted =>
      case itemId ~ category ~ itemName ~ harga ~ stok ~ isDeleted =>
        ItemWithCategory(
          Some(itemId),
          category,
          //          Category(Some(catId), catName, catDesc),
          itemName,
          harga,
          stok,
          isDeleted
        )
    }
  }
}