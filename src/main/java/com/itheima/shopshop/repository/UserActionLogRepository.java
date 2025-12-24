package com.itheima.shopshop.repository;

import com.itheima.shopshop.model.UserActionLog;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserActionLogRepository extends JpaRepository<UserActionLog, Long> {
}

