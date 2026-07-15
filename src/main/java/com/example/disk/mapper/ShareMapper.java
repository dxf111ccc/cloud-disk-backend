package com.example.disk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.disk.entity.ShareRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

/**
 * 分享Mapper接口
 */
@Mapper
public interface ShareMapper extends BaseMapper<ShareRecord> {

    /**
     * 根据分享码查询分享记录
     */
    @Select("SELECT * FROM shares WHERE share_code = #{shareCode} AND status = 1")
    ShareRecord selectByShareCode(@Param("shareCode") String shareCode);

    /**
     * 根据用户ID查询分享列表
     */
    @Select("SELECT * FROM shares WHERE user_id = #{userId} AND status = 1 ORDER BY create_time DESC")
    List<ShareRecord> selectByUserId(@Param("userId") Long userId);

    /**
     * 增加分享访问次数
     */
    @Update("UPDATE shares SET view_count = view_count + 1 WHERE id = #{id}")
    int incrementViewCount(@Param("id") Long id);
}
