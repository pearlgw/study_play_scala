package models

import anorm.*
import anorm.SqlParser.get
import play.api.libs.json._

import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

case class Cart(
    id: Option[UUID],
    item_id: UUID,
    jumlah: Int,
)

case class CartWithItemAndCategory(
    id: Option[UUID],
    item_id: Option[ItemWithCategory],
    jumlah: Int,
    total_harga: Int,
    created_at: LocalDateTime,
    updated_at: LocalDateTime
)

object Cart {
  implicit val format: OFormat[Cart] = Json.format[Cart]

  val parser: RowParser[Cart] =
    Macro.parser[Cart]("id", "item_id", "jumlah")
}

object CartWithItemAndCategory {
  private val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

  implicit val zonedDateTimeWrites: Writes[LocalDateTime] =
    Writes[LocalDateTime](dt => JsString(dt.format(formatter)))

  implicit val formatItem: OFormat[Item] = Json.format[Item]
  implicit val format: OFormat[CartWithItemAndCategory] = Json.format[CartWithItemAndCategory]

  val parser: RowParser[CartWithItemAndCategory] = {
    get[UUID]("cart_id") ~
      ItemWithCategory.parser.? ~
      get[Int]("cart_jumlah") ~
      get[Int]("cart_total_harga") ~
      get[LocalDateTime]("cart_created_at") ~
      get[LocalDateTime]("cart_updated_at") map {
        case cartId ~ item ~ cartJumlah ~ cartTotalHarga ~ created_at ~ updated_at =>
          CartWithItemAndCategory(
            Some(cartId),
            item,
            cartJumlah,
            cartTotalHarga,
            created_at,
            updated_at
          )
      }
  }
}
