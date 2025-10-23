package utils

import play.api.libs.json.JsValue
import play.api.libs.json.Json
import play.api.libs.json.Writes
import play.api.mvc.Result
import play.api.mvc.Results.BadRequest
import play.api.mvc.Results.Created
import play.api.mvc.Results.NotFound
import play.api.mvc.Results.Ok
import play.api.mvc.Results.Forbidden

import scala.collection.mutable.ListBuffer

object ResponseService {
  def ok(message: String): Result =
    Ok(Json.obj("message" -> message))

  def success[T](
      message: String,
      data: T
  )(implicit writes: Writes[T]): Result = {
    Ok(
      Json.obj(
        "message" -> message,
        "data"    -> Json.toJson[T](data)
      )
    )
  }

  def successListMessage[T](message: ListBuffer[String], data: T)(implicit
      writes: Writes[T]
  ): Result = {
    Ok(
      Json.obj(
        "message" -> Helpers.createMsg(message.toList),
        "data"    -> Json.toJson[T](data)
      )
    )
  }

  def created(message: String, data: JsValue): Result = {
    Created(
      Json.obj(
        "message" -> message,
        "data"    -> Json.toJson(data)
      )
    )
  }

  def badRequest(message: String, errMessage: String): Result = {
    BadRequest(
      Json.obj(
        "message" -> message,
        "error"   -> errMessage
      )
    )
  }

  def notFound(message: String): Result =
    NotFound(Json.obj("message" -> message))

  def forbidden(message: String, errMessage: String): Result = {
    Forbidden(
      Json.obj(
        "message" -> message,
        "error"   -> errMessage
      )
    )
  }
}
