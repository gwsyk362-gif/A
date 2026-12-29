-- 2026-12-29 清理测试上传残留；执行前请备份数据库。
-- 目标：video_resources 中标题为 test、描述为 test1 的占位视频（id=19）。
-- 已在演示库和试用库确认无 video_progress / favorites_videos 引用。
START TRANSACTION;
DELETE FROM video_resources
WHERE vid_id = 19
  AND vid_title = 'test'
  AND vid_description = 'test1';
COMMIT;
