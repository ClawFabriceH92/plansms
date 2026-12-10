package com.fabrice.plansms.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduledMessageDao {
    @Query("SELECT * FROM scheduled_messages ORDER BY targetDate ASC")
    fun observeAll(): Flow<List<ScheduledMessage>>

    @Query("SELECT * FROM scheduled_messages WHERE id = :id")
    suspend fun getById(id: Long): ScheduledMessage?

    @Query("SELECT * FROM scheduled_messages WHERE status = 'SCHEDULED'")
    suspend fun getScheduled(): List<ScheduledMessage>

    @Insert
    suspend fun insert(msg: ScheduledMessage): Long

    @Update
    suspend fun update(msg: ScheduledMessage)

    @Delete
    suspend fun delete(msg: ScheduledMessage)

    @Query("DELETE FROM scheduled_messages WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface TemplateDao {
    @Query("SELECT * FROM templates ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Template>>

    @Insert
    suspend fun insert(t: Template): Long

    @Update
    suspend fun update(t: Template)

    @Delete
    suspend fun delete(t: Template)
}

@Dao
interface SendLogDao {
    @Query("SELECT * FROM send_logs ORDER BY sentAt DESC LIMIT 200")
    fun observeRecent(): Flow<List<SendLog>>

    @Insert
    suspend fun insert(log: SendLog): Long

    @Query("DELETE FROM send_logs")
    suspend fun clear()

    /**
     * Destinataires déjà servis pour une occurrence donnée : les logs écrits
     * depuis l'heure cible du message. Sert à ne pas renvoyer un SMS à un
     * destinataire d'un groupe qui l'a déjà reçu lors d'une tentative
     * précédente (facturation en double).
     */
    @Query("SELECT phone FROM send_logs WHERE scheduledId = :scheduledId AND sentAt >= :since AND status IN ('SENT','WHATSAPP','RATTRAPAGE')")
    suspend fun phonesServedSince(scheduledId: Long, since: Long): List<String>
}

@Dao
interface ContactGroupDao {
    @Query("SELECT * FROM contact_groups ORDER BY name ASC")
    fun observeAll(): Flow<List<ContactGroup>>

    @Insert
    suspend fun insert(g: ContactGroup): Long

    @Query("DELETE FROM contact_groups WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface GroupMemberDao {
    @Query("SELECT * FROM group_members WHERE groupId = :groupId ORDER BY name ASC")
    fun observeMembers(groupId: Long): Flow<List<GroupMember>>

    @Query("SELECT * FROM group_members WHERE groupId = :groupId")
    suspend fun getMembers(groupId: Long): List<GroupMember>

    @Insert(onConflict = androidx.room.OnConflictStrategy.IGNORE)
    suspend fun insertAll(members: List<GroupMember>)

    @Query("DELETE FROM group_members WHERE groupId = :groupId AND phone = :phone")
    suspend fun delete(groupId: Long, phone: String)
}

@Dao
interface VoiceRecordingDao {
    @Query("SELECT * FROM voice_recordings ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<VoiceRecording>>

    @Insert
    suspend fun insert(r: VoiceRecording): Long

    @Update
    suspend fun update(r: VoiceRecording)

    @Delete
    suspend fun delete(r: VoiceRecording)
}

@Dao
interface InboundMessageDao {
    @Query("SELECT * FROM inbound_messages ORDER BY receivedAt DESC LIMIT 500")
    suspend fun recent(): List<InboundMessage>

    @Query("SELECT * FROM inbound_messages WHERE matchKey = :key ORDER BY receivedAt DESC LIMIT 10")
    suspend fun forKey(key: String): List<InboundMessage>

    @Insert
    suspend fun insert(m: InboundMessage)

    @Query("DELETE FROM inbound_messages WHERE receivedAt < :before")
    suspend fun purge(before: Long)
}

@Dao
interface AutoReplyRuleDao {
    @Query("SELECT * FROM auto_reply_rules WHERE id = 1")
    fun observe(): Flow<AutoReplyRule?>

    @Query("SELECT * FROM auto_reply_rules WHERE id = 1")
    suspend fun get(): AutoReplyRule?

    @Insert(onConflict = androidx.room.OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AutoReplyRule)
}

@Dao
interface RelaySlotDao {
    @Query("SELECT * FROM relay_slots ORDER BY startMin ASC")
    fun observeAll(): Flow<List<RelaySlot>>

    @Query("SELECT * FROM relay_slots")
    suspend fun getAll(): List<RelaySlot>

    @Insert
    suspend fun insert(slot: RelaySlot): Long

    @Update
    suspend fun update(slot: RelaySlot)

    @Delete
    suspend fun delete(slot: RelaySlot)
}

@Dao
interface RelayExceptionDao {
    @Query("SELECT * FROM relay_exceptions ORDER BY epochDay ASC")
    fun observeAll(): Flow<List<RelayException>>

    @Query("SELECT * FROM relay_exceptions WHERE epochDay >= :fromDay")
    suspend fun from(fromDay: Long): List<RelayException>

    @Insert
    suspend fun insert(e: RelayException): Long

    @Delete
    suspend fun delete(e: RelayException)

    @Query("DELETE FROM relay_exceptions WHERE epochDay < :beforeDay")
    suspend fun purge(beforeDay: Long)
}

@Dao
interface RelayItemDao {
    @Query("SELECT * FROM relay_items ORDER BY receivedAt DESC LIMIT 300")
    fun observeRecent(): Flow<List<RelayItem>>

    @Query("SELECT * FROM relay_items WHERE status = 'QUEUED' ORDER BY receivedAt ASC")
    suspend fun queued(): List<RelayItem>

    @Query("SELECT COUNT(*) FROM relay_items WHERE status = 'QUEUED'")
    fun observeQueuedCount(): Flow<Int>

    @Query("SELECT * FROM relay_items WHERE receivedAt >= :since ORDER BY receivedAt ASC")
    suspend fun since(since: Long): List<RelayItem>

    @Insert
    suspend fun insert(item: RelayItem): Long

    @Update
    suspend fun update(item: RelayItem)

    @Query("DELETE FROM relay_items WHERE receivedAt < :before AND status <> 'QUEUED'")
    suspend fun purge(before: Long)
}
