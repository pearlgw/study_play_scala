package repositories

import anorm.*
import models.{Item, ItemWithCategory}
import play.api.db.DBApi

import java.sql.Connection
import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class ItemRepository @Inject() (dbapi: DBApi) {
  private val db = dbapi.database("default")

  def all(): List[ItemWithCategory] = db.withConnection { implicit conn =>
    SQL"""
       SELECT
         i.id as item_id, i.name as item_name, i.harga as item_harga, i.stok as item_stok, i.created_at as item_created_at, i.updated_at as item_updated_at,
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
           i.id as item_id, i.name as item_name, i.harga as item_harga, i.stok as item_stok, i.created_at as item_created_at, i.updated_at as item_updated_at,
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

  def create(category_id: UUID, name: String, harga: Int, stok: Int): Item =
    db.withConnection { implicit conn =>
      SQL("""
        INSERT INTO items(category_id, name, harga, stok)
        VALUES({category_id}::uuid, {name}, {harga}, {stok})
        RETURNING id, category_id, name, harga, stok
      """)
        .on(
          "category_id" -> category_id,
          "name"        -> name,
          "harga"       -> harga,
          "stok"        -> stok
        )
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

  def update(
      id: String,
      category_id: UUID,
      name: String,
      harga: Int,
      stok: Int
  ): Int = db.withConnection { implicit conn =>
    SQL("""
          UPDATE items
          SET category_id = {category_id}::uuid, name = {name}, harga = {harga}, stok = {stok}
          WHERE id = {id}::uuid AND deleted_at IS NULL
        """)
      .on(
        "id"          -> id,
        "category_id" -> category_id,
        "name"        -> name,
        "harga"       -> harga,
        "stok"        -> stok
      )
      .executeUpdate()
  }

  def update2(
              id: String,
              category_id: UUID,
              name: String,
              harga: Int,
              stok: Int
            )(implicit conn: Connection): Int = {
    SQL(
      """
            UPDATE items
            SET category_id = {category_id}::uuid, name = {name}, harga = {harga}, stok = {stok}
            WHERE id = {id}::uuid AND deleted_at IS NULL
          """)
      .on(
        "id" -> id,
        "category_id" -> category_id,
        "name" -> name,
        "harga" -> harga,
        "stok" -> stok
      )
      .executeUpdate()(conn)
  }

//  def delete(id: UUID): Int = db.withConnection { implicit conn =>
//    SQL"""
//        UPDATE items
//        SET is_deleted = true
//        WHERE id = ${id}::uuid
//    """.executeUpdate()
//  }

  def delete(id: String): Int =
    db.withConnection { implicit conn => // responsenya 0 / 1
      SQL("""
           UPDATE items
           SET deleted_at = (NOW() AT TIME ZONE 'Asia/Jakarta')
           WHERE id = {id}::uuid AND deleted_at IS NULL
         """)
        .on(
          "id" -> id
        )
        .executeUpdate() // ini juga pakai parameter binding
    }
}
