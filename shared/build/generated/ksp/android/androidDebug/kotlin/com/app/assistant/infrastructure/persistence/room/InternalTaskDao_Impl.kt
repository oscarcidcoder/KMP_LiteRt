package com.app.assistant.infrastructure.persistence.room

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class InternalTaskDao_Impl(
  __db: RoomDatabase,
) : InternalTaskDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfInternalTaskEntity: EntityInsertAdapter<InternalTaskEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfInternalTaskEntity = object : EntityInsertAdapter<InternalTaskEntity>() {
      protected override fun createQuery(): String =
          "INSERT OR REPLACE INTO `internal_tasks` (`id`,`title`,`status`,`assignee`) VALUES (?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: InternalTaskEntity) {
        statement.bindText(1, entity.id)
        statement.bindText(2, entity.title)
        statement.bindText(3, entity.status)
        statement.bindText(4, entity.assignee)
      }
    }
  }

  public override suspend fun insertTask(task: InternalTaskEntity): Unit = performSuspending(__db,
      false, true) { _connection ->
    __insertAdapterOfInternalTaskEntity.insert(_connection, task)
  }

  public override suspend fun findByStatus(status: String): List<InternalTaskEntity> {
    val _sql: String = "SELECT * FROM internal_tasks WHERE status = ?"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, status)
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfStatus: Int = getColumnIndexOrThrow(_stmt, "status")
        val _columnIndexOfAssignee: Int = getColumnIndexOrThrow(_stmt, "assignee")
        val _result: MutableList<InternalTaskEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: InternalTaskEntity
          val _tmpId: String
          _tmpId = _stmt.getText(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpStatus: String
          _tmpStatus = _stmt.getText(_columnIndexOfStatus)
          val _tmpAssignee: String
          _tmpAssignee = _stmt.getText(_columnIndexOfAssignee)
          _item = InternalTaskEntity(_tmpId,_tmpTitle,_tmpStatus,_tmpAssignee)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
