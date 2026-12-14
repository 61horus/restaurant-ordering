package cn.luyirui.restaurant.mapper;

import cn.luyirui.restaurant.pojo.Customer;

import java.util.List;

public interface CustomerMapper {

    Customer findById(Integer customerId);

    List<Customer> findAll();
}
