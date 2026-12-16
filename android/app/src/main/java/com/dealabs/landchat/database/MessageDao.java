package com.dealabs.landchat.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insert(MessageEntity message);

    @Update
    void update(MessageEntity message);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND (expiresAt = 0 OR expiresAt > :now) ORDER BY timestamp ASC")
    List<MessageEntity> getMessagesForRoom(String roomId, long now);

    @Query("SELECT * FROM messages WHERE messageId = :messageId LIMIT 1")
    MessageEntity getById(String messageId);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND isPinned = 1 ORDER BY timestamp DESC LIMIT 1")
    MessageEntity getPinnedMessage(String roomId);

    @Query("SELECT * FROM messages WHERE roomId = :roomId AND content LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    List<MessageEntity> searchMessages(String roomId, String query);

    @Query("SELECT * FROM messages WHERE isStarred = 1 ORDER BY timestamp DESC")
    List<MessageEntity> getStarredMessages();

    @Query("UPDATE messages SET status = :status WHERE messageId = :messageId")
    void updateStatus(String messageId, int status);

    @Query("UPDATE messages SET content = :newContent, isEdited = 1 WHERE messageId = :messageId")
    void editMessage(String messageId, String newContent);

    @Query("UPDATE messages SET isDeleted = 1, content = 'Message deleted' WHERE messageId = :messageId")
    void softDeleteForEveryone(String messageId);

    @Query("DELETE FROM messages WHERE messageId = :messageId")
    void deleteForMe(String messageId);

    @Query("DELETE FROM messages WHERE expiresAt > 0 AND expiresAt <= :now")
    void purgeExpired(long now);

    @Query("DELETE FROM messages WHERE roomId = :roomId")
    void clearRoom(String roomId);
}
