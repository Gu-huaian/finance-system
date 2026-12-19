-- 仅用于初始化本地项目库。重复执行保留同名分类、账号和现有流水，不迁移旧表结构。
SET NAMES utf8mb4;
-- =============================================
-- 个人记账理财系统 数据库初始化脚本（MySQL 8.x）
-- 数据库：finance_db    字符集：utf8mb4
-- 来源：docs/数据库设计文档.md 第七节
-- =============================================
CREATE DATABASE IF NOT EXISTS finance_db DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE finance_db;

-- 1. 系统用户表
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户主键ID',
    username    VARCHAR(50)  NOT NULL                COMMENT '登录用户名，全局唯一',
    password    VARCHAR(100) NOT NULL                COMMENT 'BCrypt加密密码',
    nickname    VARCHAR(50)  DEFAULT NULL            COMMENT '昵称',
    email       VARCHAR(100) DEFAULT NULL            COMMENT '邮箱',
    phone       VARCHAR(20)  DEFAULT NULL            COMMENT '手机号',
    avatar      VARCHAR(255) DEFAULT NULL            COMMENT '头像地址',
    role        TINYINT      NOT NULL DEFAULT 1      COMMENT '角色：1-普通用户，2-管理员',
    status      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1-正常，0-禁用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户表';

-- 2. 收支分类表
CREATE TABLE IF NOT EXISTS category (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '分类主键ID',
    user_id     BIGINT       NOT NULL                COMMENT '所属用户ID，0表示系统预设',
    name        VARCHAR(50)  NOT NULL                COMMENT '分类名称',
    type        TINYINT      NOT NULL DEFAULT 2      COMMENT '类型：1-收入，2-支出',
    icon        VARCHAR(100) DEFAULT NULL            COMMENT '图标名称/URL',
    sort_order  INT          NOT NULL DEFAULT 0      COMMENT '排序值，越小越靠前',
    status      TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1-启用，0-停用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    UNIQUE KEY uk_user_name_type (user_id, name, type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='收支分类表';

-- 3. 资金账户表
CREATE TABLE IF NOT EXISTS account (
    id              BIGINT        NOT NULL AUTO_INCREMENT COMMENT '账户主键ID',
    user_id         BIGINT        NOT NULL                COMMENT '所属用户ID',
    name            VARCHAR(50)   NOT NULL                COMMENT '账户名称',
    type            TINYINT       NOT NULL DEFAULT 1      COMMENT '账户类型：1-现金，2-银行卡，3-支付宝，4-微信，5-其他',
    initial_balance DECIMAL(12,2) NOT NULL DEFAULT 0.00   COMMENT '初始余额',
    balance         DECIMAL(12,2) NOT NULL DEFAULT 0.00   COMMENT '当前余额',
    currency        VARCHAR(10)   NOT NULL DEFAULT 'CNY'  COMMENT '币种',
    remark          VARCHAR(255)  DEFAULT NULL            COMMENT '备注',
    status          TINYINT       NOT NULL DEFAULT 1      COMMENT '状态：1-启用，0-停用，2-已删除',
    created_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='资金账户表';

-- 4. 账单流水表
CREATE TABLE IF NOT EXISTS bill (
    id                  BIGINT        NOT NULL AUTO_INCREMENT COMMENT '账单主键ID',
    user_id             BIGINT        NOT NULL                COMMENT '所属用户ID',
    account_id          BIGINT        NOT NULL                COMMENT '发生账户ID，转账时为转出账户',
    transfer_account_id BIGINT        DEFAULT NULL            COMMENT '转账转入账户ID，非转账为空',
    category_id         BIGINT        DEFAULT NULL            COMMENT '收支分类ID，转账为空',
    type                TINYINT       NOT NULL DEFAULT 2      COMMENT '类型：1-收入，2-支出，3-转账',
    amount              DECIMAL(12,2) NOT NULL                COMMENT '金额，大于0',
    bill_time           DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记账发生时间',
    remark              VARCHAR(255)  DEFAULT NULL            COMMENT '备注',
    status              TINYINT       NOT NULL DEFAULT 1      COMMENT '状态：1-有效，0-已删除(逻辑删除)',
    created_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_time (user_id, bill_time),
    KEY idx_account_id (account_id),
    KEY idx_transfer_account (transfer_account_id),
    KEY idx_category_id (category_id),
    CONSTRAINT ck_bill_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账单流水表';

-- 5. 预算表
CREATE TABLE IF NOT EXISTS budget (
    id             BIGINT        NOT NULL AUTO_INCREMENT COMMENT '预算主键ID',
    user_id        BIGINT        NOT NULL                COMMENT '所属用户ID',
    category_id    BIGINT        DEFAULT NULL            COMMENT '关联分类ID，为空表示总预算',
    budget_type    TINYINT       NOT NULL DEFAULT 1      COMMENT '预算类型：1-总预算，2-分类预算',
    amount         DECIMAL(12,2) NOT NULL                COMMENT '预算金额，大于0',
    month          VARCHAR(7)    NOT NULL                COMMENT '预算生效月份 yyyy-MM',
    warn_threshold DECIMAL(5,2)  NOT NULL DEFAULT 80.00  COMMENT '提醒阈值(百分比)',
    status         TINYINT       NOT NULL DEFAULT 1      COMMENT '状态：1-启用，0-停用',
    created_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    KEY idx_user_month (user_id, month),
    UNIQUE KEY uk_user_month_category (user_id, month, category_id),
    CONSTRAINT ck_budget_amount CHECK (amount > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预算表';

-- 6. AI 记账记录表
CREATE TABLE IF NOT EXISTS ai_record (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '记录主键ID',
    user_id      BIGINT       NOT NULL                COMMENT '所属用户ID',
    request_text TEXT         NOT NULL                COMMENT '用户输入的原始文本',
    parse_result TEXT         DEFAULT NULL            COMMENT 'AI解析结果(JSON字符串)',
    bill_id      BIGINT       DEFAULT NULL            COMMENT '生成的账单ID，未生成则为NULL',
    status       TINYINT      NOT NULL DEFAULT 1      COMMENT '状态：1-成功，2-失败，3-已确认入账',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='AI记账记录表';

-- =============================================
-- 初始化数据：系统预设分类（user_id=0）
-- =============================================
INSERT INTO category (user_id, name, type, sort_order) VALUES
(0, '餐饮', 2, 1),
(0, '交通', 2, 2),
(0, '购物', 2, 3),
(0, '居住', 2, 4),
(0, '娱乐', 2, 5),
(0, '医疗', 2, 6),
(0, '教育', 2, 7),
(0, '其他', 2, 8),
(0, '工资', 1, 1),
(0, '奖金', 1, 2),
(0, '兼职', 1, 3),
(0, '理财收益', 1, 4),
(0, '其他', 1, 5)
ON DUPLICATE KEY UPDATE id = id;

-- =============================================
-- 初始化数据：管理员账号（初始密码 123456，BCrypt 加密）
-- =============================================
INSERT INTO sys_user (username, password, nickname, role)
VALUES ('admin', '$2a$10$bFQg9Cuv/iVoweMBzcEj0eId.w6lZxTHvA60OxY.cXsh4JFto/wI2', '系统管理员', 2)
ON DUPLICATE KEY UPDATE id = id;