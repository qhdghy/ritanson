-- 初始化首页图片配置
-- 将静态资源目录中的图片配置到对应的分类，并设置为选中状态
-- 注意：如果记录已存在，会更新为选中状态；如果不存在，会插入新记录

-- 由于表没有唯一索引，使用先删除再插入的方式（只删除相同category和image_url的记录）

-- 轮播图（carousel）
DELETE FROM `home_image_config` WHERE `category` = 'carousel' AND `image_url` = '/assets/images/home/luntu1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('carousel', '/assets/images/home/luntu1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'carousel' AND `image_url` = '/assets/images/home/luntu4.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('carousel', '/assets/images/home/luntu4.png', 1, 2);

DELETE FROM `home_image_config` WHERE `category` = 'carousel' AND `image_url` = '/assets/images/home/luntu5.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('carousel', '/assets/images/home/luntu5.png', 1, 3);

-- 福利中心（welfare）
DELETE FROM `home_image_config` WHERE `category` = 'welfare' AND `image_url` = '/assets/images/home/fulizhongxin1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('welfare', '/assets/images/home/fulizhongxin1.png', 1, 1);

-- 排行榜（rank）- 这是导致404的原因，需要配置
DELETE FROM `home_image_config` WHERE `category` = 'rank' AND `image_url` = '/assets/images/home/paihangbang1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('rank', '/assets/images/home/paihangbang1.png', 1, 1);

-- 一番赏（fanfare）- 这是导致404的原因，需要配置
DELETE FROM `home_image_config` WHERE `category` = 'fanfare' AND `image_url` = '/assets/images/home/yifanshang1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('fanfare', '/assets/images/home/yifanshang1.png', 1, 1);

-- 导航栏背景（nav_background）
DELETE FROM `home_image_config` WHERE `category` = 'nav_background' AND `image_url` = '/assets/images/home/beijing1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_background', '/assets/images/home/beijing1.png', 1, 1);

-- 导航栏图标
DELETE FROM `home_image_config` WHERE `category` = 'nav_home_1' AND `image_url` = '/assets/images/home/nav_home_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_home_1', '/assets/images/home/nav_home_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_home_2' AND `image_url` = '/assets/images/home/nav_home_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_home_2', '/assets/images/home/nav_home_2.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_fanfare_1' AND `image_url` = '/assets/images/home/nav_fanfare_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_fanfare_1', '/assets/images/home/nav_fanfare_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_fanfare_2' AND `image_url` = '/assets/images/home/nav_fanfare_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_fanfare_2', '/assets/images/home/nav_fanfare_2.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_infinite_1' AND `image_url` = '/assets/images/home/nav_infinite_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_infinite_1', '/assets/images/home/nav_infinite_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_infinite_2' AND `image_url` = '/assets/images/home/nav_infinite_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_infinite_2', '/assets/images/home/nav_infinite_2.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_mine_1' AND `image_url` = '/assets/images/home/nav_mine_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_mine_1', '/assets/images/home/nav_mine_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_mine_2' AND `image_url` = '/assets/images/home/nav_mine_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_mine_2', '/assets/images/home/nav_mine_2.png', 1, 1);

