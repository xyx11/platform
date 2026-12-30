ALTER TABLE maint_work_order
    ADD COLUMN process_instance_id varchar(64) NULL COMMENT 'Flowable 流程实例 ID' AFTER accept_time,
    ADD INDEX idx_workorder_process (process_instance_id);
