
DROP DATABASE IF EXISTS `warehouse`;
CREATE DATABASE `warehouse`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE `warehouse`;

CREATE TABLE `warehouse_user` (
  id          INT          NOT NULL AUTO_INCREMENT,
  user_code   VARCHAR(20)  NOT NULL COMMENT '操作人员代码',
  username    VARCHAR(40)  NOT NULL COMMENT '登录账号',
  password    VARCHAR(64)  NOT NULL COMMENT '密码（演示用 SHA2-256）',
  real_name   VARCHAR(40)  NOT NULL COMMENT '姓名',
  address     VARCHAR(200) NOT NULL COMMENT '家庭住址',
  role        VARCHAR(10)  NOT NULL DEFAULT 'USER' COMMENT '角色：ADMIN 管理员 / USER 操作员',
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_code  (user_code),
  UNIQUE KEY uk_username   (username),
  CONSTRAINT chk_user_role CHECK (role IN ('ADMIN','USER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='人员档案 / 登录账号 / 角色';

CREATE TABLE `warehouse_material` (
  mat_code  VARCHAR(20)  NOT NULL COMMENT '物料代码（主键，手输或自动生成）',
  mat_name  VARCHAR(50)  NOT NULL COMMENT '物料名称',
  spec      VARCHAR(50)  DEFAULT NULL COMMENT '规格型号',
  unit      VARCHAR(10)  NOT NULL DEFAULT '个' COMMENT '计量单位',
  stock     INT          NOT NULL DEFAULT 0 COMMENT '库存数量',
  remark    VARCHAR(200) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (mat_code),
  KEY idx_mat_name (mat_name),
  KEY idx_mat_spec (spec)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='物料档案';

CREATE TABLE `warehouse_inout` (
  id        BIGINT       NOT NULL AUTO_INCREMENT,
  bill_no   VARCHAR(30)  NOT NULL COMMENT '进出仓单号',
  io_type   CHAR(1)      NOT NULL COMMENT 'I=进仓 O=出仓',
  mat_code  VARCHAR(20)  NOT NULL COMMENT '物料代码',
  qty       INT          NOT NULL COMMENT '数量',
  op_date   DATE         NOT NULL COMMENT '进出仓日期',
  operator  VARCHAR(20)  NOT NULL COMMENT '操作人员代码（关联 warehouse_user.user_code，用于按角色隔离记录）',
  handler   VARCHAR(20)  NOT NULL COMMENT '经手人代码',
  remark    VARCHAR(200) DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (id),
  UNIQUE KEY uk_bill_mat (bill_no, mat_code),
  KEY idx_io_date  (op_date),
  KEY idx_io_op    (operator),
  KEY idx_io_mat   (mat_code),
  KEY idx_io_bill  (bill_no),
  CONSTRAINT chk_io_type CHECK (io_type IN ('I','O')),
  CONSTRAINT chk_io_qty  CHECK (qty > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='进出仓记录';

INSERT INTO `warehouse_user` (user_code,username,password,real_name,address,role) VALUES
 ('U001','admin', SHA2('admin',256), '占泽华-施炜烨-涂遵伟', '软件工程2402', 'ADMIN'),
 ('U002','user1', SHA2('123456',256), '经手人甲', '地址甲', 'USER');

INSERT INTO `warehouse_material` (mat_code,mat_name,spec,unit,stock) VALUES
 ('M0001','螺丝刀','6寸',  '把', 100),
 ('M0002','锤子',  '常规','把',  50),
 ('M0003','螺栓',  'M8',  '个', 500);

DELIMITER $$

DROP PROCEDURE IF EXISTS `warehouse_sp_in`$$
-- 单物料进仓，参数含单号物料数量等
CREATE PROCEDURE `warehouse_sp_in`(
  IN  p_bill_no  VARCHAR(30),
  IN  p_mat_code VARCHAR(20),
  IN  p_qty      INT,
  IN  p_op_date  DATE,
  IN  p_operator VARCHAR(20),
  IN  p_handler  VARCHAR(20),
  IN  p_remark   VARCHAR(200)
)
BEGIN
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  IF NOT EXISTS(SELECT 1 FROM `warehouse_material` WHERE mat_code = p_mat_code) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '进仓失败：物料代码不存在';
  END IF;

  IF EXISTS(SELECT 1 FROM `warehouse_inout`
             WHERE bill_no = p_bill_no AND mat_code = p_mat_code) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '进仓失败：该单号下物料已存在';
  END IF;

  START TRANSACTION;
    INSERT INTO `warehouse_inout`
      (bill_no,io_type,mat_code,qty,op_date,operator,handler,remark)
    VALUES
      (p_bill_no,'I',p_mat_code,p_qty,p_op_date,p_operator,p_handler,p_remark);

    UPDATE `warehouse_material`
       SET stock = stock + p_qty
     WHERE mat_code = p_mat_code;
  COMMIT;

  SELECT 1 AS code, 'OK' AS flag, '进仓成功' AS msg;
END$$

DROP PROCEDURE IF EXISTS `warehouse_sp_out`$$
-- 单物料出仓，参数含单号物料数量等
CREATE PROCEDURE `warehouse_sp_out`(
  IN  p_bill_no  VARCHAR(30),
  IN  p_mat_code VARCHAR(20),
  IN  p_qty      INT,
  IN  p_op_date  DATE,
  IN  p_operator VARCHAR(20),
  IN  p_handler  VARCHAR(20),
  IN  p_remark   VARCHAR(200)
)
BEGIN
  DECLARE v_stock INT DEFAULT NULL;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  START TRANSACTION;

    SELECT stock INTO v_stock
      FROM `warehouse_material`
     WHERE mat_code = p_mat_code
     FOR UPDATE;

    IF v_stock IS NULL THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '出仓失败：物料代码不存在';
    END IF;
    IF v_stock < p_qty THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '出仓失败：库存不足';
    END IF;
    IF EXISTS(SELECT 1 FROM `warehouse_inout`
               WHERE bill_no = p_bill_no AND mat_code = p_mat_code) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '出仓失败：该单号下物料已存在';
    END IF;

    INSERT INTO `warehouse_inout`
      (bill_no,io_type,mat_code,qty,op_date,operator,handler,remark)
    VALUES
      (p_bill_no,'O',p_mat_code,p_qty,p_op_date,p_operator,p_handler,p_remark);

    UPDATE `warehouse_material`
       SET stock = stock - p_qty
     WHERE mat_code = p_mat_code;
  COMMIT;

  SELECT 1 AS code, 'OK' AS flag, '出仓成功' AS msg;
END$$

DROP PROCEDURE IF EXISTS `warehouse_sp_inout_multi`$$
-- 多物料进出仓，参数含类型与明细
CREATE PROCEDURE `warehouse_sp_inout_multi`(
  IN  p_bill_no  VARCHAR(30),
  IN  p_io_type  CHAR(1),
  IN  p_items    JSON,
  IN  p_op_date  DATE,
  IN  p_operator VARCHAR(20),
  IN  p_handler  VARCHAR(20),
  IN  p_remark   VARCHAR(200)
)
BEGIN
  DECLARE v_cnt INT DEFAULT 0;
  DECLARE EXIT HANDLER FOR SQLEXCEPTION
  BEGIN
    ROLLBACK;
    RESIGNAL;
  END;

  IF EXISTS(SELECT 1 FROM `warehouse_inout`
             WHERE bill_no = p_bill_no AND io_type <> p_io_type) THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = '多物料失败：同一单号不能进仓与出仓混用';
  END IF;

  SELECT COUNT(*) INTO v_cnt
    FROM JSON_TABLE(
           p_items,
           '$[*]' COLUMNS (mat_code VARCHAR(20) PATH '$.matCode',
                            qty      INT          PATH '$.qty')
         ) AS t;
  IF v_cnt = 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '多物料失败：物料明细为空';
  END IF;

  IF EXISTS(
       SELECT 1
         FROM JSON_TABLE(p_items, '$[*]'
                         COLUMNS (mat_code VARCHAR(20) PATH '$.matCode')) jt
         LEFT JOIN `warehouse_material` m ON m.mat_code = jt.mat_code
        WHERE m.mat_code IS NULL) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '多物料失败：存在物料代码不存在';
  END IF;

  IF p_io_type = 'O' THEN
    IF EXISTS(
         SELECT 1
           FROM JSON_TABLE(p_items, '$[*]'
                           COLUMNS (mat_code VARCHAR(20) PATH '$.matCode',
                                    qty      INT          PATH '$.qty')) jt
           JOIN `warehouse_material` m ON m.mat_code = jt.mat_code
          WHERE m.stock < jt.qty) THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '多物料失败：存在物料库存不足';
    END IF;
  END IF;

  IF EXISTS(
       SELECT 1
         FROM JSON_TABLE(p_items, '$[*]'
                         COLUMNS (mat_code VARCHAR(20) PATH '$.matCode')) jt
         JOIN `warehouse_inout` t ON t.bill_no = p_bill_no AND t.mat_code = jt.mat_code) THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '多物料失败：单号下物料重复';
  END IF;

  START TRANSACTION;

    INSERT INTO `warehouse_inout`
      (bill_no,io_type,mat_code,qty,op_date,operator,handler,remark)
    SELECT p_bill_no, p_io_type, jt.mat_code, jt.qty,
           p_op_date, p_operator, p_handler, p_remark
      FROM JSON_TABLE(p_items, '$[*]'
                      COLUMNS (mat_code VARCHAR(20) PATH '$.matCode',
                               qty      INT          PATH '$.qty')) jt;

    UPDATE `warehouse_material` m
       JOIN JSON_TABLE(p_items, '$[*]'
                       COLUMNS (mat_code VARCHAR(20) PATH '$.matCode',
                                qty      INT          PATH '$.qty')) jt
         ON m.mat_code = jt.mat_code
       SET m.stock = m.stock + IF(p_io_type='I', jt.qty, -jt.qty);

  COMMIT;

  SELECT 1 AS code, 'OK' AS flag,
         CONCAT('多物料', IF(p_io_type='I','进仓','出仓'), '成功') AS msg;
END$$

DELIMITER ;
