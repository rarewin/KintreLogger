package org.tirasweel.kintrelogger.data.database

import androidx.room.TypeConverter
import org.tirasweel.kintrelogger.data.model.BodyPart

class Converters {
    @TypeConverter
    fun fromBodyPart(bodyPart: BodyPart): String {
        return bodyPart.name
    }

    @TypeConverter
    fun toBodyPart(value: String): BodyPart {
        return BodyPart.fromString(value)
    }
}
