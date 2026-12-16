package com.dealabs.landchat.database;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import java.util.List;

@Dao
public interface PeerDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsert(PeerEntity peer);

    @Query("SELECT * FROM peers WHERE peerId = :peerId LIMIT 1")
    PeerEntity getPeer(String peerId);

    @Query("SELECT * FROM peers ORDER BY isOnline DESC, displayName ASC")
    List<PeerEntity> getAllPeers();

    @Query("UPDATE peers SET isBlocked = :blocked WHERE peerId = :peerId")
    void setBlocked(String peerId, boolean blocked);

    @Query("UPDATE peers SET isMuted = :muted WHERE peerId = :peerId")
    void setMuted(String peerId, boolean muted);
}
