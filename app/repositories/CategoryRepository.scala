package repositories

import anorm.*
import models.Category
import play.api.db.DBApi

import java.util.UUID
import javax.inject.*

@Singleton
class CategoryRepository @Inject()(dbapi: DBApi) {
  private val db = dbapi.database("default")

  def all(): List[Category] = db.withConnection { implicit conn =>
    SQL"SELECT id, name, description FROM categories ORDER BY id".as(Category.parser.*) // di bantu anorm

    //    SQL"SELECT id, name AS nama, description FROM categories ORDER BY id".as(Category.parser.*) // di bantu anorm
  }

  //  def findById(id: Int): Option[Category] = db.withConnection { implicit conn =>
  //    SQL"SELECT * FROM categories WHERE id = $id".as(Category.parser.singleOpt) // di bantu anorm untuk mengambbil hasil 1 aja
  //    //    explore singleOpt dan single
  //  }

  //    def findById(id: Int): Category = db.withConnection { implicit conn =>
  //      SQL"SELECT * FROM categories WHERE id = $id".as(Category.parser.single)
  //    }

  def findById(id: String): Option[Category] = db.withConnection { implicit conn =>
    SQL"SELECT * FROM categories WHERE id = ${id}::uuid".as(Category.parser.singleOpt) // pakai parameter binding id nya
  }

  //  def create(name: String, description: Option[String]): Option[Int] = db.withConnection { implicit conn => // kenapa option int di response nya, karena output execute insert itu option long, bisa sukses berdasarkaan ID atau gagal tanpa adanya ID. kemudian karena response nya option Int, di akhir aku mapping mengubah Long ke Int
  //    SQL"""
  //      INSERT INTO categories(name, description)
  //      VALUES ($name, $description)
  //    """.executeInsert().map(x => x.toInt)
  //    //    paramenter binding data .on (berlaku create update delete), ganti id pakai uuid
  //  }

  def create(name: String, description: Option[String]): Category = db.withConnection { implicit conn =>
    SQL(
      """
          INSERT INTO categories(name, description)
          VALUES ({name}, {description})
          RETURNING id, name, description
        """
    ).on(
      "name" -> name,
      "description" -> description
    ).executeInsert(Category.parser.single)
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


//  def update(id: Int, name: String, description: Option[String]): Int = db.withConnection { implicit conn => // responsenya 0 / 1
//    SQL(
//      """
//        UPDATE categories
//        SET name = {name}, description = {description}
//        WHERE id = {id}
//      """).on(
//      "id" -> id,
//      "name" -> name,
//      "description" -> description
//    ).executeUpdate() // ini juga pakai parameter binding
//  }

    def update(id: UUID, name: String, description: Option[String]): Int = db.withConnection { implicit conn =>
      SQL"""
        UPDATE categories
        SET name = $name, description = $description
        WHERE id = ${id}::uuid
      """.executeUpdate()
    }

//    def delete(id: Int): Int = db.withConnection { implicit conn => // responsenya 0 / 1
//      SQL("DELETE FROM categories WHERE id = {id}").on( // ubah id pakai parameter binding
//        "id" -> id
//      ).executeUpdate()
//    }
  def delete(id: UUID): Int = db.withConnection { implicit conn =>
    SQL"DELETE FROM categories WHERE id = ${id}::uuid".executeUpdate()
  }
}