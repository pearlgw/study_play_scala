package repositories

import anorm.*
import models.{Category, CategoryWithDatetime}
import play.api.db.DBApi
import utils.Helpers

import java.util.UUID
import javax.inject.*

@Singleton
class CategoryRepository @Inject() (dbapi: DBApi) {
  private val db = dbapi.database("default")

//  def all(): List[CategoryWithDatetime] = db.withConnection { implicit conn =>
//    SQL"SELECT id, name, description, created_at, updated_at FROM categories WHERE deleted_at IS NULL ORDER BY created_at DESC"
//      .as(
//        CategoryWithDatetime.parser.*
//      ) // di bantu anorm
//
//    //    SQL"SELECT id, name AS nama, description FROM categories ORDER BY id".as(Category.parser.*) // di bantu anorm
//  }

  def all(
      page: Int,
      limit: Int,
      search: Option[String]
  ): (List[CategoryWithDatetime], Long) = db.withConnection { implicit conn =>
    val offset     = (page - 1) * limit
    val searchLike = search.map(s => s"%${s.toLowerCase}%").getOrElse("")

    val categories: List[CategoryWithDatetime] = SQL(
      """
      SELECT id, name, description, created_at, updated_at
      FROM categories
      WHERE deleted_at IS NULL
      AND (CASE WHEN {searchLike} = '' THEN TRUE ELSE LOWER(name) LIKE {searchLike} END)
      ORDER BY created_at DESC
      LIMIT {limit} OFFSET {offset}
    """
    ).on(
      "searchLike" -> searchLike,
      "limit"      -> limit,
      "offset"     -> offset
    ).as(CategoryWithDatetime.parser.*)

    val total: Long = SQL(
      """
      SELECT COUNT(*) FROM categories
      WHERE deleted_at IS NULL
      AND (CASE WHEN {searchLike} = '' THEN TRUE ELSE LOWER(name) LIKE {searchLike} END)
    """
    ).on(
      "searchLike" -> searchLike
    ).as(SqlParser.scalar[Long].single)

    (categories, total)
  }

  //  def findById(id: Int): Option[Category] = db.withConnection { implicit conn =>
  //    SQL"SELECT * FROM categories WHERE id = $id".as(Category.parser.singleOpt) // di bantu anorm untuk mengambbil hasil 1 aja
  //    //    explore singleOpt dan single
  //  }

  //    def findById(id: Int): Category = db.withConnection { implicit conn =>
  //      SQL"SELECT * FROM categories WHERE id = $id".as(Category.parser.single)
  //    }

//  def findById(id: String): Option[Category] = db.withConnection { implicit conn =>
//    SQL"SELECT * FROM categories WHERE id = ${id}::uuid".as(Category.parser.singleOpt) // pakai parameter binding id nya
//  }

  def findById(id: String): Option[CategoryWithDatetime] = db.withConnection {
    implicit conn =>
      SQL("""
      SELECT id, name, description, created_at, updated_at
      FROM categories
      WHERE id = {id}::uuid AND deleted_at IS NULL
      """)
        .on("id" -> id)
        .as(CategoryWithDatetime.parser.singleOpt)
  }

  //  def create(name: String, description: Option[String]): Option[Int] = db.withConnection { implicit conn => // kenapa option int di response nya, karena output execute insert itu option long, bisa sukses berdasarkaan ID atau gagal tanpa adanya ID. kemudian karena response nya option Int, di akhir aku mapping mengubah Long ke Int
  //    SQL"""
  //      INSERT INTO categories(name, description)
  //      VALUES ($name, $description)
  //    """.executeInsert().map(x => x.toInt)
  //    //    paramenter binding data .on (berlaku create update delete), ganti id pakai uuid
  //  }

  def create(category: Category): Category =
    db.withConnection { implicit conn =>
//      SQL(
//        """
//          INSERT INTO categories(name, description)
//          VALUES ({name}, {description})
//          RETURNING id, name, description
//        """
//      ).on(
//        "name"        -> name,
//        "description" -> description
//      ).executeInsert(Category.parser.single)

      val data = Map(
        "name"        -> category.name,
        "description" -> category.description.orNull
      )

      val (insertedId, errMsg) = Helpers.insertDB("categories", data, "UUID")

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
          SELECT id, name, description
          FROM categories
          WHERE id = {id}::uuid
      """)
        .on("id" -> uuid)
        .as(Category.parser.single)
    }

  //  def create(name: String, description: Option[String]): Category = db.withConnection { implicit conn =>
  //    val id =
  //      SQL"""
  //          INSERT INTO categories(name, description)
  //          VALUES($name, $description)
  //          RETURNING id, name, description
  //        """.as(Category.parser.single)
  //    id
  //  }

  def update(category: Category): Int =
    db.withConnection { implicit conn => // responsenya 0 / 1
//      SQL("""
//        UPDATE categories
//        SET name = {name}, description = {description}
//        WHERE id = {id}::uuid AND deleted_at IS NULL
//      """)
//        .on(
//          "id"          -> id,
//          "name"        -> name,
//          "description" -> description
//        )
//        .executeUpdate() // ini juga pakai parameter binding

      val data = Map(
        "name"        -> category.name,
        "description" -> category.description.orNull
      )

      val uuidStr = category.id.map(_.toString).getOrElse("")
      // WHERE condition untuk record yang belum dihapus
      val where = s"id = '$uuidStr'::uuid AND deleted_at IS NULL"

      val (affectedRows, errMsg) = Helpers.updateDB("categories", data, where)

      if (affectedRows <= 0 && errMsg.nonEmpty) {
        println(s"[ERROR update category] $errMsg")
      }

      affectedRows
    }

//  def update(id: UUID, name: String, description: Option[String]): Int =
//    db.withConnection { implicit conn =>
//      SQL"""
//        UPDATE categories
//        SET name = $name, description = $description
//        WHERE id = ${id}::uuid
//      """.executeUpdate()
//    }

//    def delete(id: String): Int = db.withConnection {
//      implicit conn => // responsenya 0 / 1
//        SQL("""DELETE FROM categories WHERE id = {id}::uuid""")
//          .on( // ubah id pakai parameter binding
//            "id" -> id
//          )
//          .executeUpdate()
//    }

//  def delete(id: UUID): Int = db.withConnection { implicit conn =>
//    SQL"DELETE FROM categories WHERE id = ${id}::uuid".executeUpdate()
//  }

//  def delete(id: String): Int = db.withConnection { implicit conn =>
//    SQL("""DELETE FROM categories WHERE id = {id}::uuid""")
//      .on("id" -> id)
//      .executeUpdate()
//  }

  def delete(id: String): Int =
    db.withConnection { implicit conn => // responsenya 0 / 1
//      SQL("""
//          UPDATE categories
//          SET deleted_at = (NOW() AT TIME ZONE 'Asia/Jakarta')
//          WHERE id = {id}::uuid AND deleted_at IS NULL
//        """)
//        .on(
//          "id" -> id
//        )
//        .executeUpdate() // ini juga pakai parameter binding

      val data = Map(
        "deleted_at" -> s"(NOW() AT TIME ZONE 'Asia/Jakarta')"
      )

      // WHERE condition untuk record yang belum dihapus
      val where = s"id = '$id'::uuid AND deleted_at IS NULL"

      val (affectedRows, errMsg) = Helpers.updateDB("categories", data, where)

      if (affectedRows <= 0 && errMsg.nonEmpty) {
        println(s"[ERROR delete category] $errMsg")
      }

      affectedRows
    }
}
