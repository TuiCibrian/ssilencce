DELETE FROM NamedQueueItemEntity;
DELETE FROM NamedQueueEntity;
INSERT INTO NamedQueueEntity (id,name,created_at,updated_at,resume_index,resume_position_ms,repeat_mode,shuffle_enabled) VALUES ('qa-long-0001','Long Album',1,1,0,20000,0,0);
INSERT INTO NamedQueueEntity (id,name,created_at,updated_at,resume_index,resume_position_ms,repeat_mode,shuffle_enabled) VALUES ('qa-q501-0002','Q5 Album 01',2,2,0,0,0,0);
INSERT INTO NamedQueueItemEntity (queue_id,"order",media_id) VALUES ('qa-long-0001',0,'138');
INSERT INTO NamedQueueItemEntity (queue_id,"order",media_id) VALUES ('qa-q501-0002',0,'375');
