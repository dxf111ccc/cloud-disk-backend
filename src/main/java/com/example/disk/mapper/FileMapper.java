package com.example.disk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.disk.entity.DiskFile;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 文件Mapper接口
 */
@Mapper
public interface FileMapper extends BaseMapper<DiskFile> {

    /**
     * 根据用户ID和父目录ID查询文件列表
     */
    @Select("SELECT * FROM files WHERE user_id = #{userId} AND parent_id = #{parentId} AND status = 1 ORDER BY type DESC, create_time DESC")
    List<DiskFile> selectFilesByParentId(@Param("userId") Long userId, @Param("parentId") Long parentId);

    /**
     * 根据用户ID查询所有文件夹（用于目录树）
     */
    @Select("SELECT * FROM files WHERE user_id = #{userId} AND type = 'FOLDER' AND status = 1 ORDER BY parent_id, name")
    List<DiskFile> selectAllFolders(@Param("userId") Long userId);

    /**
     * 根据用户ID和名称搜索文件
     */
    @Select("SELECT * FROM files WHERE user_id = #{userId} AND name LIKE CONCAT('%', #{keyword}, '%') AND status = 1 ORDER BY type DESC, create_time DESC")
    List<DiskFile> searchFiles(@Param("userId") Long userId, @Param("keyword") String keyword);
}
