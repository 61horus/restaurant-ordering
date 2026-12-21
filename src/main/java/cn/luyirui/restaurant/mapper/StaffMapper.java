package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.Staff;

public interface StaffMapper {

    Staff findByUsername(String username);
}
