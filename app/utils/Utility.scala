package utils

class Utility {
  case class ListResult[A](items: List[A], page: Int, limit: Int, total: Long)

  case class ReturnText(status: Boolean, text: String, message: String)
}
