package com.vsaas.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.vsaas.user.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {

    @Update("UPDATE sys_user SET token_version = COALESCE(token_version,0) + 1 WHERE id = #{id}")
    int bumpTokenVersion(Long id);
}
