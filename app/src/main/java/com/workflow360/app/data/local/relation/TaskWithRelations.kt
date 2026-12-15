package com.workflow360.app.data.local.relation

import androidx.room.Embedded
import androidx.room.Relation
import com.workflow360.app.data.local.entity.ApprovalRecordEntity
import com.workflow360.app.data.local.entity.TaskCommentEntity
import com.workflow360.app.data.local.entity.TaskEntity

/** A task together with its comments and approval history (one-to-many relations). */
data class TaskWithRelations(
    @Embedded val task: TaskEntity,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val comments: List<TaskCommentEntity>,
    @Relation(parentColumn = "id", entityColumn = "taskId")
    val approvals: List<ApprovalRecordEntity>
)
