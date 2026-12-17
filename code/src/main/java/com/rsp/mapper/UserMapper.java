// UserMapper.java / RoleMapper.java / ClassGroupMapper.java / StoryMapper.java / ChapterMapper.java
// LevelMapper.java / MediaAssetMapper.java / QuestionMapper.java / KnowledgePointMapper.java
// SourceMaterialMapper.java / QuestionVersionMapper.java / AuditLogMapper.java / RolePermissionMapper.java
package com.rsp.mapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.rsp.entity.User;   // 换成对应实体
public interface UserMapper extends BaseMapper<User> {}