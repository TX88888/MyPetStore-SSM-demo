package org.csu.mypetstore.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * store_user 表的实体：教学账号的登录身份与角色。
 */
@Getter
@Setter
@TableName("store_user")
public class User {

    /** BIGINT 自增主键，插入前为空，由数据库回填。 */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private String username;

    /** BCrypt 散列，不保存明文密码。 */
    private String passwordHash;

    private String displayName;

    /** CUSTOMER 或 ADMIN。 */
    private String role;

    /** ENABLED 或 DISABLED。 */
    private String status;

    private String email;

    private String phone;

    /** 由数据库 DEFAULT CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime createdAt;

    /** 由数据库 ON UPDATE CURRENT_TIMESTAMP 维护，实体只做查询读取。 */
    private LocalDateTime updatedAt;
}
