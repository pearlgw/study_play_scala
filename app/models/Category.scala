package models

import anorm.*
import anorm.SqlParser.*
import play.api.libs.json.{Json, OFormat}

import java.util.UUID

case class Category(id: Option[UUID], name: String, description: Option[String])

object Category {
  val parser: RowParser[Category] = {
    get[UUID]("id") ~
      get[String]("name") ~
      get[Option[String]]("description") map {
      case id ~ name ~ description => Category(Some(id), name, description)
    }
  }
  implicit val format: OFormat[Category] = Json.format[Category]



  //  val parser: RowParser[Category] = Macro.namedParser[Category]

  //  val parser: RowParser[Category] = Macro.parser[Category]("id", "name", "description")
}