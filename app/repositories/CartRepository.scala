package repositories

import anorm.*
import models.{Cart, CartWithItemAndCategory, ItemWithCategory}
import org.postgresql.util.PSQLException
import play.api.db.DBApi

import java.util.UUID
import javax.inject.{Inject, Singleton}

@Singleton
class CartRepository @Inject() (
                                 dbapi: DBApi,
                                 itemRepo: ItemRepository
                               ) {
  private val db = dbapi.database("default")

  def delete(id: String): Int = {
    db.withConnection { implicit conn =>
      // 1️ Ambil data cart berdasarkan id
      val cartOpt: Option[(String, Int)] =
        SQL("""
          SELECT item_id::text, jumlah
          FROM carts
          WHERE id = {id}::uuid AND deleted_at IS NULL
        """)
          .on("id" -> id)
          .as((SqlParser.str("item_id") ~ SqlParser.int("jumlah")).singleOpt)
          .map { case item_id ~ jumlah => (item_id, jumlah) }

      val (itemId, jumlah) = cartOpt.getOrElse(
        throw new Exception(
          s"Cart dengan id $id tidak ditemukan atau sudah dihapus"
        )
      )

      // 2️ Tambahkan stok item kembali
      SQL("""
        UPDATE items
        SET stok = stok + {jumlah}
        WHERE id = {item_id}::uuid
      """)
        .on("jumlah" -> jumlah, "item_id" -> itemId)
        .executeUpdate()

      // 3️ Tandai cart sebagai dihapus (soft delete)
      val deletedRows =
        SQL("""
          UPDATE carts
          SET deleted_at = (NOW() AT TIME ZONE 'Asia/Jakarta')
          WHERE id = {id}::uuid AND deleted_at IS NULL
        """)
          .on("id" -> id)
          .executeUpdate()

      deletedRows
    }
  }

  def all(): List[CartWithItemAndCategory] = db.withConnection {
    implicit conn =>
      SQL"""
       SELECT
          cart.id AS cart_id,
          cart.jumlah AS cart_jumlah,
          cart.total_harga AS cart_total_harga,
          cart.created_at AS cart_created_at,
          cart.updated_at AS cart_updated_at,

          i.id AS item_id,
          i.name AS item_name,
          i.harga AS item_harga,
          i.stok AS item_stok,
          i.created_at AS item_created_at,
          i.updated_at AS item_updated_at,

          ctg.id AS category_id,
          ctg.name AS category_name,
          ctg.description AS category_description
        FROM carts cart
        JOIN items i ON cart.item_id = i.id
        JOIN categories ctg ON i.category_id = ctg.id
       WHERE cart.deleted_at IS NULL
       ORDER BY cart.created_at DESC
      """.as(CartWithItemAndCategory.parser.*)
  }

  def findById(id: String): Option[CartWithItemAndCategory] =
    db.withConnection { implicit conn =>
      SQL("""
          SELECT
          cart.id AS cart_id,
          cart.jumlah AS cart_jumlah,
          cart.total_harga AS cart_total_harga,
          cart.created_at AS cart_created_at,
          cart.updated_at AS cart_updated_at,

          i.id AS item_id,
          i.name AS item_name,
          i.harga AS item_harga,
          i.stok AS item_stok,
          i.created_at AS item_created_at,
          i.updated_at AS item_updated_at,

          ctg.id AS category_id,
          ctg.name AS category_name,
          ctg.description AS category_description
        FROM carts cart
        JOIN items i ON cart.item_id = i.id
        JOIN categories ctg ON i.category_id = ctg.id
        WHERE cart.id = {id}::uuid AND cart.deleted_at IS NULL
           """).on("id" -> id).as(CartWithItemAndCategory.parser.singleOpt)
    }

  def create(item_id: String, jumlah: Int): Cart =
    db.withTransaction { implicit conn =>
//      val itemOpt: Option[(Int, Int)] =
//        SQL("""
//              SELECT harga, stok
//              FROM items
//              WHERE id = {item_id}::uuid
//            """)
//          .on("item_id" -> item_id)
//          .as((SqlParser.int("harga") ~ SqlParser.int("stok")).singleOpt)
//          .map { case harga ~ stok => (harga, stok) }
      
      val itemOpt: Option[ItemWithCategory] = itemRepo.findById(item_id)
      
//      val item : ItemWithCategory = itemOpt match {
//        case Some(item) => (item.harga, item.stok)
//        case None => (-1, -1)
//      } 

      // 2️ Cek stok cukup
//      if (stok < jumlah)
//        throw new Exception(s"Stok item tidak mencukupi. Stok tersedia: $stok")

      val totalHarga = itemOpt.get.harga * jumlah

      // 3️ Insert ke carts
      try {
        val cart =
          SQL("""
            INSERT INTO carts(item_id, jumlah, total_harga)
            VALUES ({item_id}::uuid, {jumlah}, {total_harga})
            RETURNING id, item_id, jumlah, total_harga
          """)
            .on(
              "item_id"     -> item_id,
              "jumlah"      -> jumlah,
              "total_harga" -> totalHarga
            )
            .as(Cart.parser.single)(conn)

        println(cart)

        // 4️ Kurangi stok item
        itemRepo.update2(
          s"${item_id}1",
          itemOpt.get.category.get.id.get,
          itemOpt.get.name,
          itemOpt.get.harga,
          itemOpt.get.stok - jumlah,
        )(conn)
//        SQL("""
//            UPDATE items
//            SET stok = stok - {jumlah}
//            WHERE id = {item_id}::uuid
//          """)
////                  .on("jumlah" -> jumlah, "item_id" -> s"89d234e5-dbc3-423d-8000-aa4d2e053c55")
//          .on("jumlah" -> jumlah, "item_id" -> s"${item_id}")
//          .executeUpdate()(conn)

        cart
      } catch
        case dbException: Exception =>
          println("err")
          Cart(None, UUID.randomUUID(), 0)
      // 5️ Kembalikan hasil insert cart

    }

  def update(id: String, item_id: String, jumlahBaru: Int): Int = {
    db.withTransaction { implicit conn =>
      // 1. Ambil data cart lama
      val cartOpt: Option[(String, Int)] =
        SQL("""
          SELECT item_id::text, jumlah
          FROM carts
          WHERE id = {id}::uuid AND deleted_at IS NULL
        """)
          .on("id" -> id)
          .as((SqlParser.str("item_id") ~ SqlParser.int("jumlah")).singleOpt)
          .map { case item_id ~ jumlah => (item_id, jumlah) }

      val (itemIdLama, jumlahLama) = cartOpt.getOrElse(
        throw new Exception(s"Cart dengan id $id tidak ditemukan")
      )

      // 2. Validasi: item_id harus sama dengan cart
      if (itemIdLama != item_id)
        throw new Exception(
          s"Item_id tidak sesuai dengan cart (harus: $itemIdLama)"
        )

      // 3. Ambil data item terkait
      val itemOpt: Option[(Int, Int)] =
        SQL("""
          SELECT harga, stok
          FROM items
          WHERE id = {item_id}::uuid
        """)
          .on("item_id" -> item_id)
          .as((SqlParser.int("harga") ~ SqlParser.int("stok")).singleOpt)
          .map { case harga ~ stok => (harga, stok) }

      val (harga, stok) = itemOpt.getOrElse(
        throw new Exception(s"Item dengan id $item_id tidak ditemukan")
      )

      // 4. Hitung selisih jumlah
      val selisih = jumlahBaru - jumlahLama

      // 5. Validasi stok
      if (stok < selisih)
        throw new Exception(s"Stok tidak mencukupi. Stok tersedia: $stok")

      // 6. Update stok item
      SQL("""
        UPDATE items
        SET stok = stok - {selisih}
        WHERE id = {item_id}::uuid
      """)
        .on("selisih" -> selisih, "item_id" -> item_id)
        .executeUpdate()

      // 7. Update cart (jumlah & total harga)
      val totalHargaBaru = harga * jumlahBaru

      val updatedRows =
        SQL("""
          UPDATE carts
          SET jumlah = {jumlah},
              total_harga = {total_harga}
          WHERE id = {id}::uuid AND deleted_at IS NULL
        """)
          .on(
            "jumlah"      -> jumlahBaru,
            "total_harga" -> totalHargaBaru,
            "id"          -> id
          )
          .executeUpdate()

      updatedRows
    }
  }
}
