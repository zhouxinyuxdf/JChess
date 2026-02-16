package com.jc.xiangqi.mapper;

import com.jc.xiangqi.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UserMapper {
    
    User findById(@Param("id") Long id);
    
    User findByUsername(@Param("username") String username);
    
    User findByEmail(@Param("email") String email);
    
    User findByUsernameOrEmail(@Param("username") String username, @Param("email") String email);
    
    int insert(User user);
    
    int update(User user);
    
    int deleteById(@Param("id") Long id);
}
