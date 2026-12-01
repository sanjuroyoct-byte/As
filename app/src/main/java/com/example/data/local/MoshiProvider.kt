package com.example.data.local

import com.example.model.McqQuestion
import com.example.model.StudentProfile
import com.example.model.StudySchedule
import com.example.model.SyncPayload
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object MoshiProvider {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val questionListAdapter = moshi.adapter<List<McqQuestion>>(
        Types.newParameterizedType(List::class.java, McqQuestion::class.java)
    )

    val stringListAdapter = moshi.adapter<List<String>>(
        Types.newParameterizedType(List::class.java, String::class.java)
    )

    val answersMapAdapter = moshi.adapter<Map<String, Int>>(
        Types.newParameterizedType(
            Map::class.java,
            String::class.java,
            Integer::class.javaObjectType
        )
    )

    val syncPayloadAdapter = moshi.adapter(SyncPayload::class.java)
    val studentProfileAdapter = moshi.adapter(StudentProfile::class.java)
    val studyScheduleAdapter = moshi.adapter(StudySchedule::class.java)
}
