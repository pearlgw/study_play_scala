package repositories

import anorm.*
import models.{Cart, Item, ItemWithCategory}
import org.postgresql.util.PSQLException
import play.api.db.DBApi
import utils.Helpers

import java.sql.Connection
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class ItemRepository @Inject() (dbapi: DBApi) {
  private val db = dbapi.database("default")

  def all(): List[ItemWithCategory] = db.withConnection { implicit conn =>
    SQL"""
       SELECT
         i.id as item_id, i.name as item_name, i.harga as item_harga, i.stok as item_stok, i.picture as item_picture, i.created_at as item_created_at, i.updated_at as item_updated_at,
         c.id as category_id , c.name as category_name , c.description as category_description
       FROM items i
       JOIN categories c ON i.category_id = c.id
       WHERE i.deleted_at IS NULL
       ORDER BY i.created_at DESC
      """.as(ItemWithCategory.parser.*) // tambah created, updatedAt
    //    SQL"SELECT id, category_id, name, harga, stok, is_deleted FROM items WHERE is_deleted=false ORDER BY id".as(Item.parser.*) // di bantu anorm
  }

//  def findById(id: UUID): Option[ItemWithCategory] = db.withConnection { implicit conn =>
//    SQL"""
//          SELECT
//         i.id as item_id, i.name as item_name, i.harga as item_harga, i.stok as item_stok, i.is_deleted as item_is_deleted,
//         c.id as category_id, c.name as category_name, c.description as category_description
//       FROM items i
//       JOIN categories c ON i.category_id = c.id
//       WHERE i.id = ${id}::uuid AND i.is_deleted = false
//         """.as(ItemWithCategory.parser.singleOpt)
//  }

  def findById(id: String): Option[ItemWithCategory] = db.withConnection {
    implicit conn =>
      SQL("""
            SELECT
           i.id as item_id, i.name as item_name, i.harga as item_harga, i.stok as item_stok, i.picture as item_picture, i.created_at as item_created_at, i.updated_at as item_updated_at,
           c.id as category_id , c.name as category_name , c.description as category_description
         FROM items i
         JOIN categories c ON i.category_id = c.id
         WHERE i.id = {id}::uuid AND i.deleted_at IS NULL
           """).on("id" -> id).as(ItemWithCategory.parser.singleOpt)
  }

//  def create(category_id: UUID, name: String, harga: Int, stok: Int): Item =
//    db.withConnection { implicit conn =>
//      SQL"""
//      INSERT INTO items(category_id, name, harga, stok, is_deleted)
//      VALUES(${category_id}::uuid, $name, $harga, $stok, false)
//      RETURNING id, category_id, name, harga, stok, is_deleted
//    """.as(Item.parser.single)
//    }

//  def create(category_id: UUID, name: String, harga: Int, stok: Int): Item =
  def create(item: Item): Item =
    db.withConnection { implicit conn =>
//      SQL("""
//        INSERT INTO items(category_id, name, harga, stok)
//        VALUES({category_id}::uuid, {name}, {harga}, {stok})
//        RETURNING id, category_id, name, harga, stok
//      """)
//        .on(
//          "category_id" -> category_id,
//          "name"        -> name,
//          "harga"       -> harga,
//          "stok"        -> stok
//        )
//        .as(Item.parser.single)

      val data = Map(
        "category_id" -> item.category_id,
        "name"        -> item.name,
        "harga"       -> item.harga,
        "stok"        -> item.stok,
        "picture"     -> item.picture.getOrElse(null)
      )

      val (insertedId, errMsg) = Helpers.insertDB("items", data, "UUID")

      if (insertedId.isEmpty) {
        throw new Exception(s"Gagal insert data: $errMsg")
      }

      // Ambil data yang baru saja diinsert
      val uuid = insertedId match {
        case Some(id: UUID) => id
        case Some(id)       => UUID.fromString(id.toString)
        case None => throw new Exception("UUID tidak ditemukan setelah insert")
      }

      SQL("""
            SELECT id, category_id, name, harga, stok, picture
            FROM items
            WHERE id = {id}::uuid
          """)
        .on("id" -> uuid)
        .as(Item.parser.single)
    }

//  def update(
//      id: UUID,
//      category_id: UUID,
//      name: String,
//      harga: Int,
//      stok: Int
//  ): Int = db.withConnection { implicit conn =>
//    SQL"""
//        UPDATE items
//        SET category_id = ${category_id}::uuid, name = $name, harga = $harga, stok = $stok
//        WHERE id = ${id}::uuid
//      """.executeUpdate()
//  }

//  def update(
//      id: String,
//      category_id: UUID,
//      name: String,
//      harga: Int,
//      stok: Int
//  ): Int = db.withConnectio
  def update(item: Item): Int = db.withConnection { implicit conn =>
//    SQL("""
//          UPDATE items
//          SET category_id = {category_id}::uuid, name = {name}, harga = {harga}, stok = {stok}
//          WHERE id = {id}::uuid AND deleted_at IS NULL
//        """)
//      .on(
//        "id"          -> id,
//        "category_id" -> category_id,
//        "name"        -> name,
//        "harga"       -> harga,
//        "stok"        -> stok
//      )
//      .executeUpdate()

    val data = Map(
      "category_id" -> item.category_id,
      "name"        -> item.name,
      "harga"       -> item.harga,
      "stok"        -> item.stok,
      "picture"     -> item.picture.getOrElse(null)
    )

    val uuidStr = item.id.map(_.toString).getOrElse("")
    // WHERE condition untuk record yang belum dihapus
    val where = s"id = '$uuidStr'::uuid AND deleted_at IS NULL"

    val (affectedRows, errMsg) = Helpers.updateDB("items", data, where)

    if (affectedRows <= 0 && errMsg.nonEmpty) {
      println(s"[ERROR update item] $errMsg")
    }

    affectedRows
  }

  def updateRef(item: Item)(implicit conn: Connection): Int = {
    val data = Map(
      "category_id" -> item.category_id,
      "name"        -> item.name,
      "harga"       -> item.harga,
      "stok"        -> item.stok,
      "picture"     -> item.picture.getOrElse(null)
    )

    val uuidStr = item.id.map(_.toString).getOrElse("")
    // WHERE condition untuk record yang belum dihapus
    val where = s"id = '$uuidStr'::uuid AND deleted_at IS NULL"

    try {
      val (affectedRows, errMsg) = Helpers.updateDB("items", data, where)
      if (affectedRows <= 0 && errMsg.nonEmpty) {
        println(s"[ERROR update item] $errMsg")
      }

      affectedRows
    }
    catch {
      case PSQLException: PSQLException => {
        println("PSQL")
        -1
      }
      case exception: Exception => {
        println("Exception")
        -1
      }
    }

  }
//  def updateRef(
//      item:Item
//  )(implicit conn: Connection): Int = {
//    SQL("""
//            UPDATE items
//            SET category_id = {category_id}::uuid, name = {name}, harga = {harga}, stok = {stok}
//            WHERE id = {id}::uuid AND deleted_at IS NULL
//          """)
//      .on(
//        "id"          -> id,
//        "category_id" -> category_id,
//        "name"        -> name,
//        "harga"       -> harga,
//        "stok"        -> stok
//      )
//      .executeUpdate()(conn)
//  }

  //  def delete(id: UUID): Int = db.withConnection { implicit conn =>
//    SQL"""
//        UPDATE items
//        SET is_deleted = true
//        WHERE id = ${id}::uuid
//    """.executeUpdate()
//  }

  def delete(id: String): Int =
    db.withConnection { implicit conn => // responsenya 0 / 1
//      SQL("""
//           UPDATE items
//           SET deleted_at = (NOW() AT TIME ZONE 'Asia/Jakarta')
//           WHERE id = {id}::uuid AND deleted_at IS NULL
//         """)
//        .on(
//          "id" -> id
//        )
//        .executeUpdate() // ini juga pakai parameter binding

      val data = Map(
        "deleted_at" -> s"(NOW() AT TIME ZONE 'Asia/Jakarta')"
      )

      // WHERE condition untuk record yang belum dihapus
      val where = s"id = '$id'::uuid AND deleted_at IS NULL"

      val (affectedRows, errMsg) = Helpers.updateDB("items", data, where)

      if (affectedRows <= 0 && errMsg.nonEmpty) {
        println(s"[ERROR delete item] $errMsg")
      }

      affectedRows
    }
}
