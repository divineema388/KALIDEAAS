package com.dealabs.landchat.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface RoomDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(ChatRoomEntity room);

    @Query("SELECT * FROM chat_rooms WHERE isArchived = 0 ORDER BY isPinned DESC, lastMessageTime DESC")
    List<ChatRoomEntity> getActiveRooms();

    @Query("SELECT * FROM chat_rooms WHERE isArchived = 1 ORDER BY lastMessageTime DESC")
    List<ChatRoomEntity> getArchivedRooms();

    @Query("SELECT * FROM chat_rooms WHERE roomId = :roomId LIMIT 1")
    ChatRoomEntity getRoom(String roomId);

    @Query("UPDATE chat_rooms SET unreadCount = 0 WHERE roomId = :roomId")
    void clearUnread(String roomId);

    @Query("UPDATE chat_rooms SET isArchived = :archived WHERE roomId = :roomId")
    void setArchived(String roomId, boolean archived);

    @Query("UPDATE chat_rooms SET isPinned = :pinned WHERE roomId = :roomId")
    void setPinned(String roomId, boolean pinned);

    @Query("DELETE FROM chat_rooms WHERE roomId = :roomId")
    void deleteRoom(String roomId);
}
