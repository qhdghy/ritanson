-- 快速修复首页图片配置（确保排行榜、一番赏、导航栏图片可见）
-- 如果配置不存在则插入，如果存在但未选中则更新为选中

-- 排行榜（rank）
DELETE FROM `home_image_config` WHERE `category` = 'rank' AND `image_url` = '/assets/images/home/paihangbang1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('rank', '/assets/images/home/paihangbang1.png', 1, 1);

-- 一番赏（fanfare）
DELETE FROM `home_image_config` WHERE `category` = 'fanfare' AND `image_url` = '/assets/images/home/yifanshang1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('fanfare', '/assets/images/home/yifanshang1.png', 1, 1);

-- 导航栏背景（nav_background）
DELETE FROM `home_image_config` WHERE `category` = 'nav_background' AND `image_url` = '/assets/images/home/beijing1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_background', '/assets/images/home/beijing1.png', 1, 1);

-- 导航栏图标 - 首页
DELETE FROM `home_image_config` WHERE `category` = 'nav_home_1' AND `image_url` = '/assets/images/home/nav_home_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_home_1', '/assets/images/home/nav_home_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_home_2' AND `image_url` = '/assets/images/home/nav_home_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_home_2', '/assets/images/home/nav_home_2.png', 1, 1);

-- 导航栏图标 - 一番赏
DELETE FROM `home_image_config` WHERE `category` = 'nav_fanfare_1' AND `image_url` = '/assets/images/home/nav_fanfare_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_fanfare_1', '/assets/images/home/nav_fanfare_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_fanfare_2' AND `image_url` = '/assets/images/home/nav_fanfare_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_fanfare_2', '/assets/images/home/nav_fanfare_2.png', 1, 1);

-- 导航栏图标 - 无限赏
DELETE FROM `home_image_config` WHERE `category` = 'nav_infinite_1' AND `image_url` = '/assets/images/home/nav_infinite_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_infinite_1', '/assets/images/home/nav_infinite_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_infinite_2' AND `image_url` = '/assets/images/home/nav_infinite_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_infinite_2', '/assets/images/home/nav_infinite_2.png', 1, 1);

-- 导航栏图标 - 我的
DELETE FROM `home_image_config` WHERE `category` = 'nav_mine_1' AND `image_url` = '/assets/images/home/nav_mine_1.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_mine_1', '/assets/images/home/nav_mine_1.png', 1, 1);

DELETE FROM `home_image_config` WHERE `category` = 'nav_mine_2' AND `image_url` = '/assets/images/home/nav_mine_2.png';
INSERT INTO `home_image_config` (`category`, `image_url`, `selected`, `sort_order`) VALUES
('nav_mine_2', '/assets/images/home/nav_mine_2.png', 1, 1);

-- 验证：查询所有配置
SELECT category, image_url, selected, sort_order 
FROM `home_image_config` 
WHERE category IN ('rank', 'fanfare', 'nav_background', 'nav_home_1', 'nav_home_2', 'nav_fanfare_1', 'nav_fanfare_2', 'nav_infinite_1', 'nav_infinite_2', 'nav_mine_1', 'nav_mine_2')
ORDER BY category, sort_order;

