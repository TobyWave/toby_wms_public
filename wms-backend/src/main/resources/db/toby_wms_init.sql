-- MySQL dump 10.13  Distrib 8.0.36, for Win64 (x86_64)
--
-- Host: 127.0.0.1    Database: toby_wms
-- ------------------------------------------------------
-- Server version	8.0.36

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Table structure for table `order_detail`
--

DROP TABLE IF EXISTS `order_detail`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_detail` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '明细ID',
  `order_id` bigint NOT NULL COMMENT '订单ID',
  `product_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '产品编码',
  `product_name` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '产品名称',
  `specification` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '规格型号',
  `unit` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '单位',
  `quantity` decimal(10,2) DEFAULT '0.00' COMMENT '数量',
  `unit_price` decimal(10,2) DEFAULT '0.00' COMMENT '单价',
  `amount` decimal(10,2) DEFAULT '0.00' COMMENT '金额',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  KEY `idx_order_id` (`order_id`),
  KEY `idx_product_code` (`product_code`),
  KEY `idx_deleted` (`deleted`),
  CONSTRAINT `fk_order_detail_order_id` FOREIGN KEY (`order_id`) REFERENCES `order_info` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB AUTO_INCREMENT=18 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单明细表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_detail`
--

LOCK TABLES `order_detail` WRITE;
/*!40000 ALTER TABLE `order_detail` DISABLE KEYS */;
INSERT INTO `order_detail` VALUES (1,1,'P001','智能仓储控制器','WMS-CTRL-001','台',10.00,8000.00,80000.00,NULL,1,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(2,1,'P002','RFID读写器','RFID-RW-200','台',20.00,2500.00,50000.00,NULL,2,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(3,1,'P003','工业级条码扫描枪','SCAN-PRO-500','把',10.00,2000.00,20000.00,NULL,3,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(4,2,'P004','仓库管理终端','TERM-WMS-100','台',5.00,12000.00,60000.00,NULL,1,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(5,2,'P005','无线手持PDA','PDA-WIRELESS-50','台',15.00,1500.00,22500.00,NULL,2,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(6,2,'P006','打印机','PRINT-LASER-300','台',5.00,1400.00,7000.00,NULL,3,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(7,3,'P007','堆垛机','STACKER-HEAVY-10T','台',2.00,80000.00,160000.00,NULL,1,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(8,3,'P008','输送线','CONVEYOR-500M','米',100.00,500.00,50000.00,NULL,2,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(9,3,'P009','分拣系统','SORT-AUTO-200','套',1.00,46800.00,46800.00,NULL,3,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(10,4,'P010','货架','SHELF-HEAVY-DUTY','组',20.00,2500.00,50000.00,NULL,1,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(11,4,'P011','托盘','PALLET-PLASTIC-1208','个',50.00,350.00,17500.00,NULL,2,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(12,4,'P012','缠绕膜','FILM-STRETCH-500','卷',30.00,200.00,6000.00,NULL,3,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(13,4,'P013','打包带','STRAP-PP-15MM','卷',50.00,100.00,5000.00,NULL,4,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(14,5,'P014','AGV小车','AGV-AUTO-500KG','台',3.00,30000.00,90000.00,NULL,1,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(15,5,'P015','充电站','CHARGE-AGV-220V','台',3.00,8000.00,24000.00,NULL,2,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(16,5,'P016','导航标识','MARKER-QR-100','个',100.00,80.00,8000.00,NULL,3,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(17,5,'P017','避障传感器','SENSOR-OBSTACLE-360','个',12.00,300.00,3600.00,NULL,4,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0);
/*!40000 ALTER TABLE `order_detail` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `order_info`
--

DROP TABLE IF EXISTS `order_info`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `order_info` (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '订单ID',
  `order_no` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '订单编号',
  `customer_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '客户名称',
  `customer_phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '客户电话',
  `order_date` date DEFAULT NULL COMMENT '订单日期',
  `delivery_date` date DEFAULT NULL COMMENT '交货日期',
  `total_amount` decimal(10,2) DEFAULT '0.00' COMMENT '订单总金额',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=待确认, 1=已确认, 2=生产中, 3=已完成, 4=已取消',
  `priority` tinyint DEFAULT '1' COMMENT '优先级: 1=低, 2=中, 3=高, 4=紧急',
  `remark` text COLLATE utf8mb4_unicode_ci COMMENT '备注',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_order_no` (`order_no`),
  KEY `idx_status` (`status`),
  KEY `idx_order_date` (`order_date`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB AUTO_INCREMENT=2013910740315480067 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='订单表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `order_info`
--

LOCK TABLES `order_info` WRITE;
/*!40000 ALTER TABLE `order_info` DISABLE KEYS */;
INSERT INTO `order_info` VALUES (1,'ORD20250112001','华为技术有限公司','0755-28765432','2025-01-12','2025-02-15',150000.00,1,3,'紧急订单，需优先安排生产','2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(2,'ORD20250112002','小米科技有限责任公司','010-88888888','2025-01-10','2025-03-01',89500.00,1,2,NULL,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(3,'ORD20250112003','阿里巴巴集团','0571-85022222','2025-01-08','2025-02-28',256800.00,2,2,'分期交付','2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(4,'ORD20250112004','腾讯科技有限公司','0755-86013388','2025-01-05','2025-02-20',78500.00,3,1,NULL,'2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(5,'ORD20250112005','百度在线网络技术公司','010-59928888','2025-01-03','2025-03-10',125600.00,1,2,'特殊规格要求','2026-01-12 15:01:17','admin','2026-01-12 15:01:17',NULL,0),(2012091874027331586,'ORD20250113001','柔柔弱弱12','213213213','2026-01-13','2026-01-17',213213.00,1,1,NULL,'2026-01-16 17:17:40',NULL,'2026-01-19 11:29:03',NULL,0),(2013910740315480066,'213213213','213213','213213','2026-01-20','2026-01-21',213123.00,1,2,NULL,'2026-01-21 17:45:11',NULL,'2026-01-21 17:45:11',NULL,0);
/*!40000 ALTER TABLE `order_info` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_button`
--

DROP TABLE IF EXISTS `sys_button`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_button` (
  `id` bigint NOT NULL COMMENT '按钮ID',
  `menu_id` bigint NOT NULL COMMENT '所属菜单ID',
  `parent_button_id` bigint DEFAULT NULL COMMENT '父按钮ID（用于从表按钮）',
  `button_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '按钮编码（如：MenuType_AddButton）',
  `button_name` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '按钮名称',
  `button_type` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '按钮类型（main=主表按钮,detail=从表按钮）',
  `detail_table_index` int DEFAULT NULL COMMENT '从表索引（从表按钮使用）',
  `icon` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '图标',
  `sort_number` int DEFAULT '999' COMMENT '排序号',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_menu_id` (`menu_id`),
  KEY `idx_parent_button_id` (`parent_button_id`),
  KEY `idx_button_code` (`button_code`),
  KEY `idx_button_type` (`button_type`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='按钮权限表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_button`
--

LOCK TABLES `sys_button` WRITE;
/*!40000 ALTER TABLE `sys_button` DISABLE KEYS */;
INSERT INTO `sys_button` VALUES (2014617253866704898,3,NULL,'btn_add',NULL,'main',NULL,'Plus',1,1,NULL,'2026-01-23 16:32:38',NULL,NULL,0,NULL),(2014617253866704899,3,NULL,'btn_edit',NULL,'main',NULL,'Edit',2,1,NULL,'2026-01-23 16:32:38',NULL,NULL,0,NULL),(2014617253866704900,3,NULL,'btn_delete',NULL,'main',NULL,'Delete',4,1,NULL,'2026-01-23 16:32:38',NULL,NULL,0,NULL),(2014617253866704901,3,NULL,'AssignRoles',NULL,'main',NULL,'User',5,1,NULL,'2026-01-23 16:32:38',NULL,NULL,0,NULL),(2014620679543525377,24,NULL,'btn_add',NULL,'main',NULL,'Plus',1,1,NULL,'2026-01-23 16:46:15',NULL,NULL,0,NULL),(2014620679543525378,24,NULL,'btn_edit',NULL,'main',NULL,'Edit',2,1,NULL,'2026-01-23 16:46:15',NULL,NULL,0,NULL),(2014620679543525379,24,NULL,'btn_delete',NULL,'main',NULL,'Delete',4,1,NULL,'2026-01-23 16:46:15',NULL,NULL,0,NULL),(2014620679543525380,24,NULL,'btn_export',NULL,'main',NULL,'Download',6,1,NULL,'2026-01-23 16:46:15',NULL,NULL,0,NULL),(2014620755489787905,2,NULL,'btn_add',NULL,'main',NULL,'Plus',1,1,NULL,'2026-01-23 16:46:33',NULL,NULL,0,NULL),(2014620755489787906,2,NULL,'btn_edit',NULL,'main',NULL,'Edit',2,1,NULL,'2026-01-23 16:46:33',NULL,NULL,0,NULL),(2014620755489787907,2,NULL,'btn_delete',NULL,'main',NULL,'Delete',4,1,NULL,'2026-01-23 16:46:33',NULL,NULL,0,NULL),(2014620755489787908,2,NULL,'AssignMenus',NULL,'main',NULL,'Lock',5,1,NULL,'2026-01-23 16:46:33',NULL,NULL,0,NULL),(2014620755489787909,2,NULL,'btn_export',NULL,'main',NULL,'Download',6,1,NULL,'2026-01-23 16:46:33',NULL,NULL,0,NULL),(2015618941276717058,23,NULL,'btn_add',NULL,'main',NULL,'Plus',1,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494274,23,NULL,'btn_edit',NULL,'main',NULL,'Edit',2,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494275,23,NULL,'btn_delete',NULL,'main',NULL,'Delete',4,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494276,23,NULL,'btn_export',NULL,'main',NULL,'Download',5,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494277,23,NULL,'btn_0_add',NULL,'detail',0,'Plus',1,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494278,23,NULL,'btn_0_edit',NULL,'detail',0,'Edit',2,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL),(2015618941293494279,23,NULL,'btn_0_delete',NULL,'detail',0,'Delete',4,1,NULL,'2026-01-26 10:52:59',NULL,NULL,0,NULL);
/*!40000 ALTER TABLE `sys_button` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_item`
--

DROP TABLE IF EXISTS `sys_dict_item`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_item` (
  `id` bigint NOT NULL COMMENT '字典项ID',
  `dict_type_id` bigint NOT NULL COMMENT '字典类型ID',
  `item_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项编码',
  `item_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项名称',
  `item_value` varchar(500) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典项值',
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  KEY `idx_dict_type_id` (`dict_type_id`),
  KEY `idx_item_code` (`item_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典项表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_item`
--

LOCK TABLES `sys_dict_item` WRITE;
/*!40000 ALTER TABLE `sys_dict_item` DISABLE KEYS */;
INSERT INTO `sys_dict_item` VALUES (1,1,'enabled','正常','1',NULL,1,1,NULL,'2026-01-09 10:39:21',NULL,'2026-01-13 15:44:28',1),(2,1,'disabled','禁用','0',NULL,1,2,NULL,'2026-01-09 10:39:21',NULL,'2026-01-13 15:44:49',1),(3,2,'male','男','1',NULL,1,1,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:21',1),(4,2,'female','女','0',NULL,1,2,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:22',1),(5,3,'yes','是','1',NULL,1,1,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:14',1),(6,3,'no','否','0',NULL,1,2,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:12',1),(7,4,'PRIORITY_LOW','低','0','',1,1,NULL,'2026-01-13 10:27:35',NULL,'2026-01-13 10:27:35',0),(8,4,'PRIORITY_MEDIUM','中','1','',1,2,NULL,'2026-01-13 10:28:23',NULL,'2026-01-13 10:28:23',0),(9,4,'PRIORITY_HIGH','高','2','',1,3,NULL,'2026-01-13 11:46:47',NULL,'2026-01-13 11:46:47',0),(10,4,'PRIORITY_URGENT','紧急','3','',1,4,NULL,'2026-01-13 11:47:51',NULL,'2026-01-13 11:47:51',0),(100,1,'enabled','启用','1',NULL,1,1,'admin','2026-01-20 16:11:53',NULL,'2026-01-20 16:11:53',0),(101,1,'disabled','禁用','0',NULL,1,2,'admin','2026-01-20 16:11:53',NULL,'2026-01-20 16:11:53',0),(102,1,'role_enabled','启用','1',NULL,1,1,'admin','2026-01-20 16:11:56',NULL,'2026-01-20 16:11:56',0),(103,1,'role_disabled','禁用','0',NULL,1,2,'admin','2026-01-20 16:11:56',NULL,'2026-01-20 16:11:56',0);
/*!40000 ALTER TABLE `sys_dict_item` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_dict_type`
--

DROP TABLE IF EXISTS `sys_dict_type`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_dict_type` (
  `id` bigint NOT NULL COMMENT '字典类型ID',
  `dict_code` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典类型编码',
  `dict_name` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '字典类型名称',
  `description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dict_code` (`dict_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典类型表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_dict_type`
--

LOCK TABLES `sys_dict_type` WRITE;
/*!40000 ALTER TABLE `sys_dict_type` DISABLE KEYS */;
INSERT INTO `sys_dict_type` VALUES (1,'user_status','用户状态','用户账户状态',1,1,NULL,'2026-01-09 10:39:21',NULL,'2026-01-13 15:53:56',1),(2,'gender','性别','性别字典',1,2,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:25',1),(3,'yes_no','是否','是否选项',1,3,NULL,'2026-01-09 10:39:21',NULL,'2026-01-20 11:57:17',1),(4,'PRIORITY','优先级','优先级',1,1,NULL,'2026-01-13 09:12:03',NULL,'2026-01-13 09:12:03',0);
/*!40000 ALTER TABLE `sys_dict_type` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_language`
--

DROP TABLE IF EXISTS `sys_language`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_language` (
  `id` bigint NOT NULL COMMENT '语言ID',
  `code` varchar(10) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '语言代码，如: zh-CN, en-US, th-TH',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '语言名称，如: 简体中文, English, 泰语',
  `native_name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '本地语言名称',
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '国旗图标emoji',
  `is_default` tinyint(1) DEFAULT '0' COMMENT '是否默认语言: 0=否, 1=是',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_sort_number` (`sort_number`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='语言配置表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_language`
--

LOCK TABLES `sys_language` WRITE;
/*!40000 ALTER TABLE `sys_language` DISABLE KEYS */;
INSERT INTO `sys_language` VALUES (1,'zh-CN','简体中文','简体中文','🇨🇳',1,1,1,0,NULL,'2026-01-14 17:17:36',NULL,'2026-01-14 17:17:36',NULL),(2,'en-US','English','English','🇺🇸',0,2,1,0,NULL,'2026-01-14 17:17:36',NULL,'2026-01-14 17:17:36',NULL),(3,'th-TH','泰语','ภาษาไทย','🇹🇭',0,3,1,0,NULL,'2026-01-14 17:17:36',NULL,'2026-01-14 17:17:36',NULL);
/*!40000 ALTER TABLE `sys_language` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_menu`
--

DROP TABLE IF EXISTS `sys_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu` (
  `id` bigint NOT NULL COMMENT '菜单ID',
  `page_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面名称',
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `type_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型编码',
  `menu_position_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单位置编码',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `url` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单地址/路由路径',
  `link_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'internal' COMMENT '链接类型: internal=内部路由, external=外部链接, iframe=内嵌页面',
  `sql_text` text COLLATE utf8mb4_unicode_ci COMMENT 'SQL查询语句',
  `config_json` text COLLATE utf8mb4_unicode_ci COMMENT '菜单配置JSON',
  `i18n_json` text COLLATE utf8mb4_unicode_ci COMMENT '多语言配置JSON',
  `table_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据库表名，用于生成按钮SQL语句',
  `page_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'simple' COMMENT '页面类型: simple=简单页面, master_detail=主从表页面, directory=菜单目录',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  KEY `idx_parent_id` (`parent_id`),
  KEY `idx_type_code` (`type_code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`),
  KEY `idx_sort_number` (`sort_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单表-SQL配置菜单';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_menu`
--

LOCK TABLES `sys_menu` WRITE;
/*!40000 ALTER TABLE `sys_menu` DISABLE KEYS */;
INSERT INTO `sys_menu` VALUES (1,'菜单管理','Operation','MenuType_Menu','MenuPosition_Sidebar',100,4,'/system/menu','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"菜单管理\",\n    \"en-US\": \"Menu Management\"\n  }\n}','','simple',0,1,'admin','2025-12-30 15:15:16',NULL,'2026-01-19 15:13:51',NULL),(2,'角色管理','Postcard','MenuType_Menu','MenuPosition_Sidebar',200,4,'','internal','SELECT * FROM sys_role WHERE deleted = 0','{\"columnList\":[{\"field\":\"id\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":true,\"columnName\":\"ID\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":true},{\"field\":\"name\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"角色名\",\"dataSource\":\"\",\"isReadonly\":false,\"isRequired\":false,\"showInEdit\":true,\"isSearchable\":true,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"code\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"角色编号\",\"dataSource\":\"\",\"isReadonly\":false,\"isRequired\":false,\"showInEdit\":true,\"isSearchable\":true,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"description\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"说明\",\"dataSource\":\"\",\"isReadonly\":false,\"isRequired\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"status\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"状态\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_Boolean\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"deleted\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"软删除\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_Boolean\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"create_by\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"创建人\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"create_time\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"创建时间\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_DateTime\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"update_by\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"更新人\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"update_time\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"更新时间\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_DateTime\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"remark\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":false,\"columnName\":\"备注\",\"dataSource\":\"\",\"isReadonly\":true,\"isRequired\":false,\"showInEdit\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false}],\"buttonList\":[{\"buttonCode\":\"btn_add\",\"buttonName\":\"新增\",\"icon\":\"Plus\",\"typeCode\":\"ButtonType_AddButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":1,\"url\":\"-- 新增角色管理\\nINSERT INTO sys_role (\\n    id,\\n    name,\\n    code,\\n    description\\n)\\nVALUES (\\n    #{id},\\n    #{name},\\n    #{code},\\n    #{description}\\n);\",\"sqlText\":\"-- 新增角色管理\\nINSERT INTO sys_role (\\n    id,\\n    name,\\n    code,\\n    description\\n)\\nVALUES (\\n    #{id},\\n    #{name},\\n    #{code},\\n    #{description}\\n);\",\"apiUrl\":\"\",\"apiMethod\":\"\",\"apiParams\":\"\"},{\"url\":\"-- 更新角色管理\\r\\nUPDATE sys_role\\r\\nSET name = #{name},\\r\\n    code = #{code},\\r\\n    description = #{description},\\r\\n    status = #{status}\\r\\nWHERE id = #{id};\",\"icon\":\"Edit\",\"typeCode\":\"ButtonType_EditButton\",\"buttonCode\":\"btn_edit\",\"buttonName\":\"编辑\",\"sortNumber\":2,\"menuPositionCode\":\"MenuPosition_Row\"},{\"url\":\"-- 删除角色管理\\r\\nDELETE FROM sys_role\\r\\nWHERE id = #{id};\",\"icon\":\"Delete\",\"typeCode\":\"ButtonType_DeleteButton\",\"buttonCode\":\"btn_delete\",\"buttonName\":\"删除\",\"sortNumber\":4,\"menuPositionCode\":\"MenuPosition_Row\"},{\"icon\":\"Lock\",\"pageUrl\":\"/system/role-menu-permission\",\"typeCode\":\"ButtonType_CustomDialog\",\"buttonCode\":\"AssignMenus\",\"buttonName\":\"配置权限\",\"dialogType\":\"\",\"sortNumber\":5,\"displayMode\":\"drawer\",\"menuPositionCode\":\"MenuPosition_Row\",\"pageType\":\"component\",\"pageValue\":\"RoleMenuDialog\"},{\"url\":\"-- 导出角色管理\\r\\nSELECT * FROM sys_role;\",\"icon\":\"Download\",\"typeCode\":\"ButtonType_ExportButton\",\"buttonCode\":\"btn_export\",\"buttonName\":\"导出\",\"sortNumber\":6,\"menuPositionCode\":\"MenuPosition_ButtonBar\"}]}','{\n  \"menuName\": {\n    \"en-US\": \"Role Management\",\n    \"zh-CN\": \"角色管理\"\n  },\n  \"columns\": {\n    \"id\": {\n      \"label\": {\n        \"zh-CN\": \"ID\"\n      }\n    },\n    \"code\": {\n      \"label\": {\n        \"zh-CN\": \"角色编号\"\n      }\n    },\n    \"name\": {\n      \"label\": {\n        \"zh-CN\": \"角色名\"\n      }\n    },\n    \"remark\": {\n      \"label\": {\n        \"zh-CN\": \"备注\"\n      }\n    },\n    \"status\": {\n      \"label\": {\n        \"zh-CN\": \"状态\"\n      }\n    },\n    \"deleted\": {\n      \"label\": {\n        \"zh-CN\": \"软删除\"\n      }\n    },\n    \"create_by\": {\n      \"label\": {\n        \"zh-CN\": \"创建人\"\n      }\n    },\n    \"update_by\": {\n      \"label\": {\n        \"zh-CN\": \"更新人\"\n      }\n    },\n    \"create_time\": {\n      \"label\": {\n        \"zh-CN\": \"创建时间\"\n      }\n    },\n    \"description\": {\n      \"label\": {\n        \"zh-CN\": \"说明\"\n      }\n    },\n    \"update_time\": {\n      \"label\": {\n        \"zh-CN\": \"更新时间\"\n      }\n    }\n  },\n  \"buttons\": {\n    \"btn_add\": {\n      \"label\": {\n        \"zh-CN\": \"新增\"\n      }\n    },\n    \"btn_edit\": {\n      \"label\": {\n        \"zh-CN\": \"编辑\"\n      }\n    },\n    \"btn_view\": {\n      \"label\": {\n        \"zh-CN\": \"查看\"\n      }\n    },\n    \"btn_delete\": {\n      \"label\": {\n        \"zh-CN\": \"删除\"\n      }\n    },\n    \"btn_export\": {\n      \"label\": {\n        \"zh-CN\": \"导出\"\n      }\n    },\n    \"AssignMenus\": {\n      \"label\": {\n        \"en-US\": \"Configure Permissions\",\n        \"zh-CN\": \"配置权限\"\n      }\n    }\n  }\n}','sys_role','simple',0,1,'admin','2025-12-30 15:15:16',NULL,'2026-01-23 16:46:33',NULL),(3,'用户管理','UserFilled','MenuType_Menu','MenuPosition_Sidebar',300,4,'','internal','SELECT *  FROM sys_user WHERE deleted = 0','{\"columnList\":[{\"field\":\"id\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":true,\"columnName\":\"ID\",\"dataSource\":\"\",\"isReadonly\":false,\"isRequired\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":true,\"hiddenInForm\":true},{\"field\":\"username\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"用户名\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":true,\"controlTypeCode\":\"ControlType_String\",\"validationRules\":{\"required\":true},\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"password\",\"width\":\"\",\"isHidden\":true,\"showInAdd\":true,\"columnName\":\"密码\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_Password\",\"validationRules\":{\"required\":true},\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"nickname\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"姓名\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":true,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":true,\"isPrimaryKey\":false},{\"field\":\"email\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"邮箱\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"phone\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"手机号\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"avatar\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"头像URL\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"status\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":false,\"columnName\":\"状态\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_Boolean\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"deleted\",\"width\":\"\",\"isHidden\":true,\"columnName\":\"软删除\",\"dataSource\":\"\",\"isReadonly\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_Boolean\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"create_by\",\"width\":\"\",\"isHidden\":true,\"columnName\":\"创建人\",\"dataSource\":\"\",\"isReadonly\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"create_time\",\"width\":\"\",\"isHidden\":true,\"columnName\":\"创建时间\",\"dataSource\":\"\",\"isReadonly\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_DateTime\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"update_by\",\"width\":\"\",\"isHidden\":true,\"columnName\":\"更新人\",\"dataSource\":\"\",\"isReadonly\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"update_time\",\"width\":\"\",\"isHidden\":true,\"columnName\":\"更新时间\",\"dataSource\":\"\",\"isReadonly\":false,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_DateTime\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false},{\"field\":\"remark\",\"width\":\"\",\"isHidden\":false,\"showInAdd\":true,\"columnName\":\"备注\",\"dataSource\":\"\",\"isReadonly\":false,\"showInEdit\":true,\"isSearchable\":false,\"controlTypeCode\":\"ControlType_String\",\"isFuzzySearchable\":false,\"isPrimaryKey\":false}],\"buttonList\":[{\"buttonCode\":\"btn_add\",\"buttonName\":\"新增\",\"icon\":\"Plus\",\"typeCode\":\"ButtonType_AddButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":1,\"url\":\"-- 新增用户管理\\nINSERT INTO sys_user (\\n    id,\\n    username,\\n    password,\\n    nickname,\\n    email,\\n    phone,\\n    avatar,\\n    remark\\n)\\nVALUES (\\n    #{id},\\n    #{username},\\n    #{password},\\n    #{nickname},\\n    #{email},\\n    #{phone},\\n    #{avatar},\\n    #{remark}\\n);\",\"sqlText\":\"-- 新增用户管理\\nINSERT INTO sys_user (\\n    id,\\n    username,\\n    password,\\n    nickname,\\n    email,\\n    phone,\\n    avatar,\\n    remark\\n)\\nVALUES (\\n    #{id},\\n    #{username},\\n    #{password},\\n    #{nickname},\\n    #{email},\\n    #{phone},\\n    #{avatar},\\n    #{remark}\\n);\",\"apiUrl\":\"\",\"apiMethod\":\"\",\"apiParams\":\"\"},{\"buttonCode\":\"btn_edit\",\"buttonName\":\"编辑\",\"icon\":\"Edit\",\"typeCode\":\"ButtonType_EditButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":2,\"url\":\"-- 更新用户管理\\nUPDATE sys_user\\nSET\\n    username = #{username},\\n    password = #{password},\\n    nickname = #{nickname},\\n    email = #{email},\\n    phone = #{phone},\\n    avatar = #{avatar},\\n    remark = #{remark}\\nWHERE id = #{id};\"},{\"url\":\"-- 删除用户管理\\r\\nDELETE FROM sys_user\\r\\nWHERE id = #{id};\",\"icon\":\"Delete\",\"typeCode\":\"ButtonType_DeleteButton\",\"buttonCode\":\"btn_delete\",\"buttonName\":\"删除\",\"sortNumber\":4,\"menuPositionCode\":\"MenuPosition_Row\"},{\"icon\":\"User\",\"pageUrl\":\"UserRoleDialog\",\"typeCode\":\"ButtonType_CustomDialog\",\"buttonCode\":\"AssignRoles\",\"buttonName\":\"分配角色\",\"dialogType\":\"UserRoleDialog\",\"sortNumber\":5,\"displayMode\":\"dialog\",\"menuPositionCode\":\"MenuPosition_Row\",\"pageType\":\"component\",\"pageValue\":\"UserRoleDialog\"}]}','{\n  \"menuName\": {\n    \"zh-CN\": \"用户管理\",\n    \"en-US\": \"User Management\"\n  },\n  \"columns\": {\n    \"id\": {\n      \"label\": {\n        \"zh-CN\": \"ID\"\n      }\n    },\n    \"username\": {\n      \"label\": {\n        \"zh-CN\": \"用户名\"\n      }\n    },\n    \"password\": {\n      \"label\": {\n        \"zh-CN\": \"密码\"\n      }\n    },\n    \"nickname\": {\n      \"label\": {\n        \"zh-CN\": \"姓名\"\n      }\n    },\n    \"email\": {\n      \"label\": {\n        \"zh-CN\": \"邮箱\"\n      }\n    },\n    \"phone\": {\n      \"label\": {\n        \"zh-CN\": \"手机号\"\n      }\n    },\n    \"avatar\": {\n      \"label\": {\n        \"zh-CN\": \"头像URL\"\n      }\n    },\n    \"status\": {\n      \"label\": {\n        \"zh-CN\": \"状态\"\n      }\n    },\n    \"deleted\": {\n      \"label\": {\n        \"zh-CN\": \"软删除\"\n      }\n    },\n    \"create_by\": {\n      \"label\": {\n        \"zh-CN\": \"创建人\"\n      }\n    },\n    \"create_time\": {\n      \"label\": {\n        \"zh-CN\": \"创建时间\"\n      }\n    },\n    \"update_by\": {\n      \"label\": {\n        \"zh-CN\": \"更新人\"\n      }\n    },\n    \"update_time\": {\n      \"label\": {\n        \"zh-CN\": \"更新时间\"\n      }\n    },\n    \"remark\": {\n      \"label\": {\n        \"zh-CN\": \"备注\"\n      }\n    }\n  },\n  \"buttons\": {\n    \"btn_add\": {\n      \"label\": {\n        \"zh-CN\": \"新增\"\n      }\n    },\n    \"btn_edit\": {\n      \"label\": {\n        \"zh-CN\": \"编辑\"\n      }\n    },\n    \"btn_view\": {\n      \"label\": {\n        \"zh-CN\": \"查看\"\n      }\n    },\n    \"btn_delete\": {\n      \"label\": {\n        \"zh-CN\": \"删除\"\n      }\n    },\n    \"btn_export\": {\n      \"label\": {\n        \"zh-CN\": \"导出\"\n      }\n    },\n    \"AssignRoles\": {\n      \"label\": {\n        \"zh-CN\": \"分配角色\"\n      }\n    }\n  }\n}','sys_user','simple',1,1,'admin','2025-12-30 15:15:16',NULL,'2026-01-23 16:32:38',NULL),(4,'系统管理','Menu','MenuType_Menu','MenuPosition_Sidebar',999,0,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"系统管理\",\n    \"en-US\": \"System Administration\"\n  }\n}','','simple',0,1,NULL,'2025-12-30 15:33:33',NULL,'2026-01-19 15:13:39',NULL),(7,'接口管理','Link','MenuType_Menu','MenuPosition_Sidebar',990,18,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"接口管理\",\n    \"en-US\": \"Interface Management\"\n  }\n}','','simple',0,1,NULL,'2025-12-31 14:55:40',NULL,'2026-01-19 15:13:22',NULL),(8,'工艺管理','Notification','MenuType_Menu','MenuPosition_Sidebar',500,0,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"工艺管理\",\n    \"en-US\": \"Process Management\"\n  }\n}','','simple',0,1,NULL,'2025-12-31 14:59:42',NULL,'2026-01-19 15:12:40',NULL),(9,'基础管理','Document','MenuType_Menu','MenuPosition_Sidebar',100,0,'','internal','','','{\"menuName\":{\"zh-CN\":\"基础管理\",\"en-US\":\"Basic Management\"}}',NULL,'simple',0,1,NULL,'2025-12-31 15:10:39',NULL,'2026-01-06 14:51:37',NULL),(10,'入库管理','Bottom','MenuType_Menu','MenuPosition_Sidebar',200,0,'','internal','','','{\"menuName\":{\"zh-CN\":\"入库管理\",\"en-US\":\"Warehouse Inbound Management\"}}','','simple',0,1,NULL,'2025-12-31 15:14:26',NULL,'2026-01-19 15:01:02',NULL),(11,'出库管理','Top','MenuType_Menu','MenuPosition_Sidebar',300,0,'','internal','','','{\"menuName\":{\"zh-CN\":\"出库管理\",\"en-US\":\"Warehouse Outbound Management\"}}',NULL,'simple',0,1,NULL,'2025-12-31 15:14:53',NULL,'2026-01-04 13:56:22',NULL),(12,'库存管理','HomeFilled','MenuType_Menu','MenuPosition_Sidebar',400,0,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"库存管理\",\n    \"en-US\": \"Inventory Management\"\n  }\n}','','simple',0,1,NULL,'2025-12-31 15:15:54',NULL,'2026-01-19 15:11:31',NULL),(13,'报表分析','DataBoard','MenuType_Menu','MenuPosition_Sidebar',900,0,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"报表分析\",\n    \"en-US\": \"Report Analysis\"\n  }\n}','','simple',0,1,NULL,'2026-01-04 13:49:33',NULL,'2026-01-19 15:12:50',NULL),(18,'系统集成','MoreFilled','MenuType_Menu','MenuPosition_Sidebar',960,0,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"系统集成\",\n    \"en-US\": \"System Integration\"\n  }\n}','','simple',0,1,NULL,'2026-01-06 11:22:28',NULL,'2026-01-19 15:13:01',NULL),(19,'定时任务','Clock','MenuType_Menu','MenuPosition_Sidebar',500,18,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"定时任务\",\n    \"en-US\": \"Scheduled Tasks\"\n  }\n}','','simple',0,1,NULL,'2026-01-06 11:23:35',NULL,'2026-01-19 15:13:13',NULL),(20,'系统日志','Document','MenuType_Menu','MenuPosition_Sidebar',900,4,'','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"系统日志\",\n    \"en-US\": \"System Logs\"\n  }\n}','','simple',0,1,NULL,'2026-01-06 11:25:22',NULL,'2026-01-19 15:16:50',NULL),(21,'数据字典','Coin','MenuType_Menu','MenuPosition_Sidebar',300,4,'/system/dict','internal','','','{\n  \"menuName\": {\n    \"zh-CN\": \"数据字典\",\n    \"en-US\": \"Data Dictionary\"\n  }\n}','','simple',0,1,NULL,'2026-01-06 14:34:59',NULL,'2026-01-19 15:14:40',NULL),(22,'按钮API测试','Promotion','MenuType_Menu','MenuPosition_Sidebar',100,4,'','internal','select *\nfrom order_info where deleted = 0','{\"columnList\":[{\"field\":\"id\",\"width\":\"80\",\"controlTypeCode\":\"ControlType_Number\",\"isHidden\":false,\"isReadonly\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"ID\"},{\"field\":\"order_no\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单编号\"},{\"field\":\"customer_name\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"客户名称\"},{\"field\":\"customer_phone\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"客户电话\"},{\"field\":\"order_date\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单日期\"},{\"field\":\"delivery_date\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"交货日期\"},{\"field\":\"total_amount\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单总金额\"},{\"field\":\"status\",\"width\":\"100\",\"controlTypeCode\":\"ControlType_Boolean\",\"isHidden\":false,\"isReadonly\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"状态\"},{\"field\":\"priority\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"状态\"},{\"field\":\"remark\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"备注\"},{\"field\":\"create_time\",\"width\":\"180\",\"controlTypeCode\":\"ControlType_DateTime\",\"isHidden\":false,\"isReadonly\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建时间\"},{\"field\":\"create_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建人\"},{\"field\":\"update_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新时间\"},{\"field\":\"update_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新人\"},{\"field\":\"deleted\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"软删除\"}],\"buttonList\":[{\"buttonCode\":\"test_scenario1\",\"icon\":\"VideoPlay\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":1,\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario1-no-data\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"action\\\": \\\"test\\\", \\\"description\\\": \\\"测试无数据调用API\\\"}\",\"buttonName\":\"场景1-无数据\"},{\"buttonCode\":\"test_scenario2\",\"icon\":\"Notebook\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":2,\"menuPositionCode\":\"MenuPosition_Row\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario2-single-row\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"id\\\": \\\"#{id}\\\", \\\"customer_name\\\": \\\"#{customer_name}\\\", \\\"operation\\\": \\\"process\\\"}\",\"buttonName\":\"场景2-单行\"},{\"buttonCode\":\"test_scenario3\",\"icon\":\"Files\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":3,\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario3-multiple-rows\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"operation\\\": \\\"batch-process\\\"}\",\"buttonName\":\"场景3-多行\"},{\"buttonCode\":\"test_add\",\"icon\":\"Plus\",\"typeCode\":\"MenuType_AddButton\",\"sortNumber\":4,\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario4-form-submit\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"mode\\\": \\\"add\\\", \\\"order_no\\\": \\\"#{order_no}\\\",\\\"customer_name\\\":\\\"customer_name\\\"}\",\"buttonName\":\"新增测试\"},{\"buttonCode\":\"test_edit\",\"icon\":\"Edit\",\"typeCode\":\"MenuType_EditButton\",\"sortNumber\":5,\"menuPositionCode\":\"MenuPosition_Row\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario4-form-submit\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"mode\\\": \\\"edit\\\", \\\"targetId\\\": \\\"#{id}\\\"}\",\"buttonName\":\"编辑测试\"},{\"buttonCode\":\"test_scenario5\",\"icon\":\"MagicStick\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":6,\"menuPositionCode\":\"MenuPosition_Row\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario5-template-replace\",\"apiMethod\":\"POST\",\"apiParams\":\"{\\\"action\\\": \\\"approve\\\", \\\"targetId\\\": \\\"#{id}\\\", \\\"status\\\": \\\"#{status}\\\", \\\"comment\\\": \\\"模板变量替换测试\\\"}\",\"buttonName\":\"场景5-模板\"},{\"buttonCode\":\"test_get\",\"icon\":\"Connection\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":7,\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario-get\",\"apiMethod\":\"GET\",\"apiParams\":\"{\\\"test\\\": \\\"get-request\\\"}\",\"buttonName\":\"GET测试\"},{\"buttonCode\":\"test_put\",\"icon\":\"Refresh\",\"typeCode\":\"MenuType_OperationButton\",\"sortNumber\":8,\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"url\":\"\",\"sqlText\":\"\",\"apiUrl\":\"/test/button/scenario-put\",\"apiMethod\":\"PUT\",\"apiParams\":\"{\\\"operation\\\": \\\"update\\\"}\",\"buttonName\":\"PUT测试\"}]}','{\n  \"menuName\": {\n    \"zh-CN\": \"按钮API测试\",\n    \"en-US\": \"Button API Testing\"\n  },\n  \"columns\": {\n    \"id\": {\n      \"label\": {\n        \"zh-CN\": \"ID\"\n      }\n    },\n    \"order_no\": {\n      \"label\": {\n        \"zh-CN\": \"订单编号\"\n      }\n    },\n    \"customer_name\": {\n      \"label\": {\n        \"zh-CN\": \"客户名称\"\n      }\n    },\n    \"customer_phone\": {\n      \"label\": {\n        \"zh-CN\": \"客户电话\"\n      }\n    },\n    \"order_date\": {\n      \"label\": {\n        \"zh-CN\": \"订单日期\"\n      }\n    },\n    \"delivery_date\": {\n      \"label\": {\n        \"zh-CN\": \"交货日期\"\n      }\n    },\n    \"total_amount\": {\n      \"label\": {\n        \"zh-CN\": \"订单总金额\"\n      }\n    },\n    \"status\": {\n      \"label\": {\n        \"zh-CN\": \"状态\"\n      }\n    },\n    \"priority\": {\n      \"label\": {\n        \"zh-CN\": \"状态\"\n      }\n    },\n    \"remark\": {\n      \"label\": {\n        \"zh-CN\": \"备注\"\n      }\n    },\n    \"create_time\": {\n      \"label\": {\n        \"zh-CN\": \"创建时间\"\n      }\n    },\n    \"create_by\": {\n      \"label\": {\n        \"zh-CN\": \"创建人\"\n      }\n    },\n    \"update_time\": {\n      \"label\": {\n        \"zh-CN\": \"更新时间\"\n      }\n    },\n    \"update_by\": {\n      \"label\": {\n        \"zh-CN\": \"更新人\"\n      }\n    },\n    \"deleted\": {\n      \"label\": {\n        \"zh-CN\": \"软删除\"\n      }\n    }\n  },\n  \"buttons\": {\n    \"test_scenario1\": {\n      \"label\": {\n        \"zh-CN\": \"场景1-无数据\"\n      }\n    },\n    \"test_scenario2\": {\n      \"label\": {\n        \"zh-CN\": \"场景2-单行\"\n      }\n    },\n    \"test_scenario3\": {\n      \"label\": {\n        \"zh-CN\": \"场景3-多行\"\n      }\n    },\n    \"test_add\": {\n      \"label\": {\n        \"zh-CN\": \"新增测试\"\n      }\n    },\n    \"test_edit\": {\n      \"label\": {\n        \"zh-CN\": \"编辑测试\"\n      }\n    },\n    \"test_scenario5\": {\n      \"label\": {\n        \"zh-CN\": \"场景5-模板\"\n      }\n    },\n    \"test_get\": {\n      \"label\": {\n        \"zh-CN\": \"GET测试\"\n      }\n    },\n    \"test_put\": {\n      \"label\": {\n        \"zh-CN\": \"PUT测试\"\n      }\n    }\n  }\n}','order_info','simple',1,1,'system','2026-01-12 10:22:02',NULL,'2026-01-19 15:14:13','用于测试按钮API调用功能的5种场景'),(23,'订单管理','Tickets','MenuType_Menu','MenuPosition_Sidebar',100,12,'','internal','select *\nfrom order_info where deleted = 0','{\"columnList\":[{\"field\":\"id\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"ID\",\"isPrimaryKey\":true,\"hiddenInForm\":true},{\"field\":\"order_no\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单编号\",\"isPrimaryKey\":false},{\"field\":\"customer_name\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"客户名称\",\"isPrimaryKey\":false},{\"field\":\"customer_phone\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"客户电话\",\"isPrimaryKey\":false},{\"field\":\"order_date\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Date\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单日期\",\"isPrimaryKey\":false},{\"field\":\"delivery_date\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Date\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"交货日期\",\"isPrimaryKey\":false},{\"field\":\"total_amount\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单总金额\",\"isPrimaryKey\":false},{\"field\":\"status\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Select\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"状态\",\"isPrimaryKey\":false},{\"field\":\"priority\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Select\",\"dataSource\":\"DIC:4\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"优先级\",\"isPrimaryKey\":false},{\"field\":\"remark\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"备注\",\"isPrimaryKey\":false},{\"field\":\"create_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建时间\",\"isPrimaryKey\":false},{\"field\":\"create_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建人\",\"isPrimaryKey\":false},{\"field\":\"update_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新时间\",\"isPrimaryKey\":false},{\"field\":\"update_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":true,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新人\",\"isPrimaryKey\":false},{\"field\":\"deleted\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"软删除\",\"isPrimaryKey\":false}],\"buttonList\":[{\"buttonCode\":\"btn_add\",\"buttonName\":\"新增\",\"icon\":\"Plus\",\"typeCode\":\"ButtonType_AddButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":1,\"url\":\"-- 新增订单管理\\nINSERT INTO order_info (\\n    id,\\n    order_no,\\n    customer_name,\\n    customer_phone,\\n    order_date,\\n    delivery_date,\\n    total_amount,\\n    priority\\n)\\nVALUES (\\n    #{id},\\n    #{order_no},\\n    #{customer_name},\\n    #{customer_phone},\\n    #{order_date},\\n    #{delivery_date},\\n    #{total_amount},\\n    #{priority}\\n);\",\"sqlText\":\"-- 新增订单管理\\nINSERT INTO order_info (\\n    id,\\n    order_no,\\n    customer_name,\\n    customer_phone,\\n    order_date,\\n    delivery_date,\\n    total_amount,\\n    priority\\n)\\nVALUES (\\n    #{id},\\n    #{order_no},\\n    #{customer_name},\\n    #{customer_phone},\\n    #{order_date},\\n    #{delivery_date},\\n    #{total_amount},\\n    #{priority}\\n);\",\"apiUrl\":\"\",\"apiMethod\":\"\",\"apiParams\":\"\"},{\"buttonCode\":\"btn_edit\",\"icon\":\"Edit\",\"typeCode\":\"ButtonType_EditButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":2,\"url\":\"-- 更新订单管理\\nUPDATE order_info\\nSET order_no = #{order_no},\\n    customer_name = #{customer_name},\\n    customer_phone = #{customer_phone},\\n    order_date = #{order_date},\\n    delivery_date = #{delivery_date},\\n    total_amount = #{total_amount},\\n    priority = #{priority}\\nWHERE id = #{id};\",\"sqlText\":\"-- 更新订单管理\\nUPDATE order_info\\nSET order_no = #{order_no},\\n    customer_name = #{customer_name},\\n    customer_phone = #{customer_phone},\\n    order_date = #{order_date},\\n    delivery_date = #{delivery_date},\\n    total_amount = #{total_amount},\\n    priority = #{priority}\\nWHERE id = #{id};\",\"apiUrl\":\"\",\"apiMethod\":\"\",\"apiParams\":\"\",\"buttonName\":\"编辑\"},{\"buttonCode\":\"btn_delete\",\"icon\":\"Delete\",\"typeCode\":\"ButtonType_DeleteButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":4,\"url\":\"-- 删除订单管理\\nDELETE FROM order_info\\nWHERE id = #{id};\",\"buttonName\":\"删除\"},{\"buttonCode\":\"btn_export\",\"icon\":\"Download\",\"typeCode\":\"ButtonType_ExportButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":5,\"url\":\"-- 导出订单管理\\nSELECT * FROM order_info;\",\"buttonName\":\"导出\"}],\"detailTables\":[{\"tableLabel\":\"订单明细\",\"tableName\":\"order_detail\",\"masterKey\":\"id\",\"foreignKey\":\"order_id\",\"sqlText\":\"select *\\nfrom order_detail where deleted = 0\",\"columnList\":[{\"field\":\"id\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"ID\",\"isPrimaryKey\":true},{\"field\":\"order_id\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"订单ID\",\"isPrimaryKey\":false},{\"field\":\"product_code\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"产品编码\",\"isPrimaryKey\":false},{\"field\":\"product_name\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"产品名称\",\"isPrimaryKey\":false},{\"field\":\"specification\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"规格型号\",\"isPrimaryKey\":false},{\"field\":\"unit\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"单位\",\"isPrimaryKey\":false},{\"field\":\"quantity\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"数量\",\"isPrimaryKey\":false},{\"field\":\"unit_price\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"单价\",\"isPrimaryKey\":false},{\"field\":\"amount\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"金额\",\"isPrimaryKey\":false},{\"field\":\"remark\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"备注\",\"isPrimaryKey\":false},{\"field\":\"sort_number\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"排序号\",\"isPrimaryKey\":false},{\"field\":\"create_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建时间\",\"isPrimaryKey\":false},{\"field\":\"create_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建人\",\"isPrimaryKey\":false},{\"field\":\"update_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新时间\",\"isPrimaryKey\":false},{\"field\":\"update_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新人\",\"isPrimaryKey\":false},{\"field\":\"deleted\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"软删除\",\"isPrimaryKey\":false}],\"buttonList\":[{\"buttonCode\":\"btn_0_add\",\"icon\":\"Plus\",\"typeCode\":\"ButtonType_AddButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":1,\"sqlText\":\"-- 新增订单明细\\nINSERT INTO order_detail (\\n    order_id,\\n    product_code,\\n    product_name,\\n    specification,\\n    unit,\\n    quantity,\\n    unit_price,\\n    amount,\\n    sort_number\\n)\\nVALUES (\\n    #{order_id},\\n    #{product_code},\\n    #{product_name},\\n    #{specification},\\n    #{unit},\\n    #{quantity},\\n    #{unit_price},\\n    #{amount},\\n    #{sort_number}\\n);\",\"buttonName\":\"新增\"},{\"buttonCode\":\"btn_0_edit\",\"icon\":\"Edit\",\"typeCode\":\"ButtonType_EditButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":2,\"sqlText\":\"-- 更新订单明细\\nUPDATE order_detail\\nSET\\n    order_id = #{order_id},\\n    product_code = #{product_code},\\n    product_name = #{product_name},\\n    specification = #{specification},\\n    unit = #{unit},\\n    quantity = #{quantity},\\n    unit_price = #{unit_price},\\n    amount = #{amount},\\n    sort_number = #{sort_number}\\nWHERE id = #{id};\",\"buttonName\":\"编辑\"},{\"buttonCode\":\"btn_0_delete\",\"icon\":\"Delete\",\"typeCode\":\"ButtonType_DeleteButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":4,\"sqlText\":\"-- 删除订单明细\\nDELETE FROM order_detail\\nWHERE id = #{id};\",\"buttonName\":\"删除\"}]}]}','{\n  \"menuName\": {\n    \"zh-CN\": \"订单管理\",\n    \"en-US\": \"Order Management\"\n  },\n  \"columns\": {\n    \"id\": {\n      \"label\": {\n        \"zh-CN\": \"ID\",\n        \"en-US\": \"ID\"\n      }\n    },\n    \"order_no\": {\n      \"label\": {\n        \"zh-CN\": \"订单编号\",\n        \"en-US\": \"Order No\"\n      }\n    },\n    \"customer_name\": {\n      \"label\": {\n        \"zh-CN\": \"客户名称\",\n        \"en-US\": \"Customer Name\"\n      }\n    },\n    \"customer_phone\": {\n      \"label\": {\n        \"zh-CN\": \"客户电话\",\n        \"en-US\": \"Customer Phone\"\n      }\n    },\n    \"order_date\": {\n      \"label\": {\n        \"zh-CN\": \"订单日期\",\n        \"en-US\": \"Order Date\"\n      }\n    },\n    \"delivery_date\": {\n      \"label\": {\n        \"zh-CN\": \"交货日期\",\n        \"en-US\": \"Delivery Date\"\n      }\n    },\n    \"total_amount\": {\n      \"label\": {\n        \"zh-CN\": \"订单总金额\",\n        \"en-US\": \"Total Amount\"\n      }\n    },\n    \"status\": {\n      \"label\": {\n        \"zh-CN\": \"状态\",\n        \"en-US\": \"Status\"\n      }\n    },\n    \"priority\": {\n      \"label\": {\n        \"zh-CN\": \"优先级\",\n        \"en-US\": \"Priority\"\n      }\n    },\n    \"remark\": {\n      \"label\": {\n        \"zh-CN\": \"备注\",\n        \"en-US\": \"Remark\"\n      }\n    },\n    \"create_time\": {\n      \"label\": {\n        \"zh-CN\": \"创建时间\",\n        \"en-US\": \"Create Tme\"\n      }\n    },\n    \"create_by\": {\n      \"label\": {\n        \"zh-CN\": \"创建人\",\n        \"en-US\": \"Create By\"\n      }\n    },\n    \"update_time\": {\n      \"label\": {\n        \"zh-CN\": \"更新时间\",\n        \"en-US\": \"Update Time\"\n      }\n    },\n    \"update_by\": {\n      \"label\": {\n        \"zh-CN\": \"更新人\",\n        \"en-US\": \"Update By\"\n      }\n    },\n    \"deleted\": {\n      \"label\": {\n        \"zh-CN\": \"软删除\",\n        \"en-US\": \"Deleted\"\n      }\n    }\n  },\n  \"buttons\": {\n    \"btn_add\": {\n      \"label\": {\n        \"zh-CN\": \"新增\",\n        \"en-US\": \"Add\"\n      }\n    },\n    \"btn_edit\": {\n      \"label\": {\n        \"zh-CN\": \"编辑\",\n        \"en-US\": \"Edit\"\n      }\n    },\n    \"btn_view\": {\n      \"label\": {\n        \"zh-CN\": \"查看\",\n        \"en-US\": \"View\"\n      }\n    },\n    \"btn_delete\": {\n      \"label\": {\n        \"zh-CN\": \"删除\",\n        \"en-US\": \"Delete\"\n      }\n    },\n    \"btn_export\": {\n      \"label\": {\n        \"zh-CN\": \"导出\",\n        \"en-US\": \"Export\"\n      }\n    }\n  },\n  \"detailTables\": {\n    \"0\": {\n      \"tableLabel\": {\n        \"zh-CN\": \"订单明细\",\n        \"en-US\": \"Order Detail\"\n      },\n      \"columns\": {\n        \"id\": {\n          \"label\": {\n            \"zh-CN\": \"ID\",\n            \"en-US\": \"ID\"\n          }\n        },\n        \"order_id\": {\n          \"label\": {\n            \"zh-CN\": \"订单ID\",\n            \"en-US\": \"Order Id\"\n          }\n        },\n        \"product_code\": {\n          \"label\": {\n            \"zh-CN\": \"产品编码\",\n            \"en-US\": \"Product Code\"\n          }\n        },\n        \"product_name\": {\n          \"label\": {\n            \"zh-CN\": \"产品名称\",\n            \"en-US\": \"Product Name\"\n          }\n        },\n        \"specification\": {\n          \"label\": {\n            \"zh-CN\": \"规格型号\",\n            \"en-US\": \"Specification\"\n          }\n        },\n        \"unit\": {\n          \"label\": {\n            \"zh-CN\": \"单位\",\n            \"en-US\": \"Unit\"\n          }\n        },\n        \"quantity\": {\n          \"label\": {\n            \"zh-CN\": \"数量\",\n            \"en-US\": \"Quantity\"\n          }\n        },\n        \"unit_price\": {\n          \"label\": {\n            \"zh-CN\": \"单价\",\n            \"en-US\": \"Unit_price\"\n          }\n        },\n        \"amount\": {\n          \"label\": {\n            \"zh-CN\": \"金额\",\n            \"en-US\": \"Amount\"\n          }\n        },\n        \"remark\": {\n          \"label\": {\n            \"zh-CN\": \"备注\",\n            \"en-US\": \"Remark\"\n          }\n        },\n        \"sort_number\": {\n          \"label\": {\n            \"zh-CN\": \"排序号\",\n            \"en-US\": \"Sort Number\"\n          }\n        },\n        \"create_time\": {\n          \"label\": {\n            \"zh-CN\": \"创建时间\",\n            \"en-US\": \"Create Time\"\n          }\n        },\n        \"create_by\": {\n          \"label\": {\n            \"zh-CN\": \"创建人\",\n            \"en-US\": \"Create By\"\n          }\n        },\n        \"update_time\": {\n          \"label\": {\n            \"zh-CN\": \"更新时间\",\n            \"en-US\": \"Update Time\"\n          }\n        },\n        \"update_by\": {\n          \"label\": {\n            \"zh-CN\": \"更新人\",\n            \"en-US\": \"Update By\"\n          }\n        },\n        \"deleted\": {\n          \"label\": {\n            \"zh-CN\": \"软删除\",\n            \"en-US\": \"Deleted\"\n          }\n        }\n      },\n      \"buttons\": {\n        \"btn_0_add\": {\n          \"label\": {\n            \"zh-CN\": \"新增\",\n            \"en-US\": \"Add\"\n          }\n        },\n        \"btn_0_edit\": {\n          \"label\": {\n            \"zh-CN\": \"编辑\",\n            \"en-US\": \"Edit\"\n          }\n        },\n        \"btn_0_view\": {\n          \"label\": {\n            \"zh-CN\": \"查看\",\n            \"en-US\": \"View\"\n          }\n        },\n        \"btn_0_delete\": {\n          \"label\": {\n            \"zh-CN\": \"删除\",\n            \"en-US\": \"Delete\"\n          }\n        },\n        \"btn_0_export\": {\n          \"label\": {\n            \"zh-CN\": \"导出\",\n            \"en-US\": \"Export\"\n          }\n        }\n      }\n    }\n  }\n}','order_info','master_detail',1,1,NULL,'2026-01-12 15:10:56',NULL,'2026-01-26 10:52:59',NULL),(24,'语言管理','ChatSquare','MenuType_Menu','MenuPosition_Sidebar',150,4,'','internal','select *\nfrom sys_language where deleted = 0','{\"columnList\":[{\"field\":\"id\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"ID\",\"isPrimaryKey\":true},{\"field\":\"code\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"语言代码\",\"isPrimaryKey\":false},{\"field\":\"name\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"语言名称\",\"isPrimaryKey\":false},{\"field\":\"native_name\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"本地语言名称\",\"isPrimaryKey\":false},{\"field\":\"icon\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"国旗图标emoji\",\"isPrimaryKey\":false},{\"field\":\"is_default\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"是否默认语言\",\"isPrimaryKey\":false},{\"field\":\"sort_number\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Number\",\"dataSource\":\"\",\"isReadonly\":false,\"isHidden\":false,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":true,\"showInEdit\":true,\"columnName\":\"排序号\",\"isPrimaryKey\":false},{\"field\":\"status\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"状态\",\"isPrimaryKey\":false},{\"field\":\"deleted\",\"width\":\"\",\"controlTypeCode\":\"ControlType_Boolean\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"软删除\",\"isPrimaryKey\":false},{\"field\":\"create_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建人\",\"isPrimaryKey\":false},{\"field\":\"create_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"创建时间\",\"isPrimaryKey\":false},{\"field\":\"update_by\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新人\",\"isPrimaryKey\":false},{\"field\":\"update_time\",\"width\":\"\",\"controlTypeCode\":\"ControlType_DateTime\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"更新时间\",\"isPrimaryKey\":false},{\"field\":\"remark\",\"width\":\"\",\"controlTypeCode\":\"ControlType_String\",\"dataSource\":\"\",\"isReadonly\":true,\"isHidden\":true,\"isSearchable\":false,\"isFuzzySearchable\":false,\"isRequired\":false,\"showInAdd\":false,\"showInEdit\":false,\"columnName\":\"备注\",\"isPrimaryKey\":false}],\"buttonList\":[{\"buttonCode\":\"btn_add\",\"buttonName\":\"新增\",\"icon\":\"Plus\",\"typeCode\":\"ButtonType_AddButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":1,\"url\":\"-- 新增语言管理\\nINSERT INTO sys_language (\\n    id,\\n    code,\\n    name,\\n    native_name,\\n    icon,\\n    is_default,\\n    sort_number\\n)\\nVALUES (\\n    #{id},\\n    #{code},\\n    #{name},\\n    #{native_name},\\n    #{icon},\\n    #{is_default},\\n    #{sort_number}\\n);\"},{\"buttonCode\":\"btn_edit\",\"buttonName\":\"编辑\",\"icon\":\"Edit\",\"typeCode\":\"ButtonType_EditButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":2,\"url\":\"-- 更新语言管理\\nUPDATE sys_language\\nSET\\n    code = #{code},\\n    name = #{name},\\n    native_name = #{native_name},\\n    icon = #{icon},\\n    is_default = #{is_default},\\n    sort_number = #{sort_number}\\nWHERE id = #{id};\"},{\"buttonCode\":\"btn_delete\",\"buttonName\":\"删除\",\"icon\":\"Delete\",\"typeCode\":\"ButtonType_DeleteButton\",\"menuPositionCode\":\"MenuPosition_Row\",\"sortNumber\":4,\"url\":\"-- 删除语言管理\\nDELETE FROM sys_language\\nWHERE id = #{id};\"},{\"buttonCode\":\"btn_export\",\"buttonName\":\"导出\",\"icon\":\"Download\",\"typeCode\":\"ButtonType_ExportButton\",\"menuPositionCode\":\"MenuPosition_ButtonBar\",\"sortNumber\":6,\"url\":\"-- 导出语言管理\\nSELECT * FROM sys_language;\"}]}','{\n  \"menuName\": {\n    \"zh-CN\": \"语言管理\",\n    \"en-US\": \"Language Management\"\n  },\n  \"columns\": {\n    \"id\": {\n      \"label\": {\n        \"zh-CN\": \"ID\"\n      }\n    },\n    \"code\": {\n      \"label\": {\n        \"zh-CN\": \"语言代码\"\n      }\n    },\n    \"name\": {\n      \"label\": {\n        \"zh-CN\": \"语言名称\"\n      }\n    },\n    \"native_name\": {\n      \"label\": {\n        \"zh-CN\": \"本地语言名称\"\n      }\n    },\n    \"icon\": {\n      \"label\": {\n        \"zh-CN\": \"国旗图标emoji\"\n      }\n    },\n    \"is_default\": {\n      \"label\": {\n        \"zh-CN\": \"是否默认语言\"\n      }\n    },\n    \"sort_number\": {\n      \"label\": {\n        \"zh-CN\": \"排序号\"\n      }\n    },\n    \"status\": {\n      \"label\": {\n        \"zh-CN\": \"状态\"\n      }\n    },\n    \"deleted\": {\n      \"label\": {\n        \"zh-CN\": \"软删除\"\n      }\n    },\n    \"create_by\": {\n      \"label\": {\n        \"zh-CN\": \"创建人\"\n      }\n    },\n    \"create_time\": {\n      \"label\": {\n        \"zh-CN\": \"创建时间\"\n      }\n    },\n    \"update_by\": {\n      \"label\": {\n        \"zh-CN\": \"更新人\"\n      }\n    },\n    \"update_time\": {\n      \"label\": {\n        \"zh-CN\": \"更新时间\"\n      }\n    },\n    \"remark\": {\n      \"label\": {\n        \"zh-CN\": \"备注\"\n      }\n    }\n  },\n  \"buttons\": {\n    \"btn_add\": {\n      \"label\": {\n        \"zh-CN\": \"新增\"\n      }\n    },\n    \"btn_edit\": {\n      \"label\": {\n        \"zh-CN\": \"编辑\"\n      }\n    },\n    \"btn_soft_delete\": {\n      \"label\": {\n        \"zh-CN\": \"删除\"\n      }\n    },\n    \"btn_view\": {\n      \"label\": {\n        \"zh-CN\": \"查看\"\n      }\n    },\n    \"btn_delete\": {\n      \"label\": {\n        \"zh-CN\": \"删除\"\n      }\n    },\n    \"btn_export\": {\n      \"label\": {\n        \"zh-CN\": \"导出\"\n      }\n    }\n  }\n}','sys_language','simple',0,1,NULL,'2026-01-15 10:20:19',NULL,'2026-01-23 16:46:15',NULL);
/*!40000 ALTER TABLE `sys_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role`
--

DROP TABLE IF EXISTS `sys_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role` (
  `id` bigint NOT NULL COMMENT '角色ID',
  `name` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色名称',
  `code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '角色编码',
  `description` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '角色描述',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role`
--

LOCK TABLES `sys_role` WRITE;
/*!40000 ALTER TABLE `sys_role` DISABLE KEYS */;
INSERT INTO `sys_role` VALUES (1,'超级管理员','ROLE_ADMIN','拥有系统所有权限',1,0,'admin','2025-12-30 15:15:16',NULL,'2025-12-30 15:15:16',NULL),(2,'操作员','ROLE_OPERATOR','拥有基础操作权限',1,0,'admin','2025-12-30 15:15:16',NULL,'2025-12-30 15:15:16',NULL),(2013912562140782593,'设备工程师','ROLE_MECHANICAL','',1,0,NULL,'2026-01-21 17:52:26',NULL,'2026-01-21 17:52:26',NULL),(2013913052945653762,'工艺','ROLE_TECHNOLOGY','',1,0,NULL,'2026-01-21 17:54:23',NULL,'2026-01-21 17:54:23',NULL);
/*!40000 ALTER TABLE `sys_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_button`
--

DROP TABLE IF EXISTS `sys_role_button`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_button` (
  `id` bigint NOT NULL COMMENT '主键ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `button_id` bigint NOT NULL COMMENT '按钮ID',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识: 0=未删除, 1=已删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_button` (`role_id`,`button_id`,`deleted`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_button_id` (`button_id`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色按钮关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_button`
--

LOCK TABLES `sys_role_button` WRITE;
/*!40000 ALTER TABLE `sys_role_button` DISABLE KEYS */;
INSERT INTO `sys_role_button` VALUES (2015686749406662662,2,2015618941276717058,NULL,'2026-01-26 15:22:25',NULL,NULL,0),(2015686749406662663,2,2015618941293494274,NULL,'2026-01-26 15:22:25',NULL,NULL,0),(2015686749406662664,2,2015618941293494277,NULL,'2026-01-26 15:22:25',NULL,NULL,0),(2015686749406662665,2,2015618941293494278,NULL,'2026-01-26 15:22:25',NULL,NULL,0);
/*!40000 ALTER TABLE `sys_role_button` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_role_menu`
--

DROP TABLE IF EXISTS `sys_role_menu`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_role_menu` (
  `id` bigint NOT NULL COMMENT 'ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_role_menu` (`role_id`,`menu_id`),
  KEY `idx_role_id` (`role_id`),
  KEY `idx_menu_id` (`menu_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_role_menu`
--

LOCK TABLES `sys_role_menu` WRITE;
/*!40000 ALTER TABLE `sys_role_menu` DISABLE KEYS */;
INSERT INTO `sys_role_menu` VALUES (2013905599159934977,1,9,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599159934978,1,10,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599159934979,1,11,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043841,1,12,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043842,1,23,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043843,1,8,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043844,1,13,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043845,1,18,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043846,1,19,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043847,1,7,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043848,1,4,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599227043849,1,1,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599289958402,1,22,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599298347010,1,24,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599298347011,1,2,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599298347012,1,3,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599298347013,1,21,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2013905599298347014,1,20,1,0,'admin','2026-01-21 17:24:46',NULL,NULL,NULL),(2015686749389885442,2,9,1,0,'admin','2026-01-26 15:22:25',NULL,NULL,NULL),(2015686749406662658,2,10,1,0,'admin','2026-01-26 15:22:25',NULL,NULL,NULL),(2015686749406662659,2,11,1,0,'admin','2026-01-26 15:22:25',NULL,NULL,NULL),(2015686749406662660,2,12,1,0,'admin','2026-01-26 15:22:25',NULL,NULL,NULL),(2015686749406662661,2,23,1,0,'admin','2026-01-26 15:22:25',NULL,NULL,NULL);
/*!40000 ALTER TABLE `sys_role_menu` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user`
--

DROP TABLE IF EXISTS `sys_user`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user` (
  `id` bigint NOT NULL COMMENT '用户ID',
  `username` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '用户名',
  `password` varchar(200) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '密码',
  `nickname` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '昵称',
  `email` varchar(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '邮箱',
  `phone` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '手机号',
  `avatar` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '头像URL',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_status` (`status`),
  KEY `idx_deleted` (`deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user`
--

LOCK TABLES `sys_user` WRITE;
/*!40000 ALTER TABLE `sys_user` DISABLE KEYS */;
INSERT INTO `sys_user` VALUES (1,'admin','$2a$10$ivLUyeBB0Vd.2nAI0ce5Tu3HdAlR2vJFWh4TXNTzK5PKdJqrw1XxW','超级管理员','admin@wms.com','13800138000',NULL,1,0,'admin','2025-12-30 15:15:16','admin','2026-01-22 15:03:45',NULL),(2,'operator','$2a$10$SXVlYHm1xJLuEIF03gg.Iudlaj.MvjWVz.i60/0kC9rik47FyKLPK','操作员','operator@wms.com','13800138001',NULL,1,0,'admin','2025-12-30 15:15:16',NULL,'2026-01-22 15:00:29',NULL);
/*!40000 ALTER TABLE `sys_user` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Table structure for table `sys_user_role`
--

DROP TABLE IF EXISTS `sys_user_role`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_user_role` (
  `id` bigint NOT NULL COMMENT 'ID',
  `user_id` bigint NOT NULL COMMENT '用户ID',
  `role_id` bigint NOT NULL COMMENT '角色ID',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态: 0=禁用, 1=启用',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '创建人',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '更新人',
  `update_time` datetime DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_role` (`user_id`,`role_id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';
/*!40101 SET character_set_client = @saved_cs_client */;

--
-- Dumping data for table `sys_user_role`
--

LOCK TABLES `sys_user_role` WRITE;
/*!40000 ALTER TABLE `sys_user_role` DISABLE KEYS */;
INSERT INTO `sys_user_role` VALUES (1,1,1,1,0,'admin','2025-12-30 15:15:16',NULL,'2025-12-30 15:15:16',NULL),(2,2,2,1,1,'admin','2025-12-30 15:15:16',NULL,'2026-01-22 15:23:20',NULL),(2014147323392237570,4,2013912562140782593,1,0,NULL,'2026-01-22 09:25:18',NULL,NULL,NULL),(2014237428912005121,2,2013912562140782593,1,0,NULL,'2026-01-22 15:23:20',NULL,NULL,NULL);
/*!40000 ALTER TABLE `sys_user_role` ENABLE KEYS */;
UNLOCK TABLES;

--
-- Dumping routines for database 'toby_wms'
--
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;

--
-- Table structure for table `sys_menu_archive`
--
-- Dump completed on 2026-01-26 15:32:46

--
-- Table structure for table `sys_menu_archive`
--

DROP TABLE IF EXISTS `sys_menu_archive`;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `sys_menu_archive` (
  `id` bigint NOT NULL COMMENT '归档ID',
  `menu_id` bigint NOT NULL COMMENT '菜单ID',
  `page_name` varchar(100) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '页面名称',
  `icon` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单图标',
  `type_code` varchar(50) COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '类型编码',
  `menu_position_code` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单位置编码',
  `sort_number` int DEFAULT '0' COMMENT '排序号',
  `parent_id` bigint DEFAULT '0' COMMENT '父菜单ID',
  `url` varchar(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '菜单地址/路由路径',
  `link_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'internal' COMMENT '链接类型',
  `sql_text` text COLLATE utf8mb4_unicode_ci COMMENT 'SQL查询语句',
  `config_json` text COLLATE utf8mb4_unicode_ci COMMENT '菜单配置JSON',
  `i18n_json` text COLLATE utf8mb4_unicode_ci COMMENT '多语言配置JSON',
  `table_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '数据库表名',
  `page_type` varchar(20) COLLATE utf8mb4_unicode_ci DEFAULT 'simple' COMMENT '页面类型',
  `status` tinyint(1) DEFAULT '1' COMMENT '状态',
  `deleted` tinyint(1) DEFAULT '0' COMMENT '删除标识',
  `remark` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '备注',
  `change_description` varchar(500) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '变更说明',
  `archive_time` datetime DEFAULT CURRENT_TIMESTAMP COMMENT '归档时间',
  `archive_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '归档人',
  `create_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '原创建人',
  `create_time` datetime DEFAULT NULL COMMENT '原创建时间',
  `update_by` varchar(50) COLLATE utf8mb4_unicode_ci DEFAULT NULL COMMENT '原更新人',
  `update_time` datetime DEFAULT NULL COMMENT '原更新时间',
  PRIMARY KEY (`id`),
  KEY `idx_menu_id` (`menu_id`),
  KEY `idx_archive_time` (`archive_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单配置归档表';
/*!40101 SET character_set_client = @saved_cs_client */;
