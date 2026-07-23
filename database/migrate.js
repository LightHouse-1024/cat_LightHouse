/**
 * 唐师猫谱 - 数据迁移脚本
 * 将 EMAS 云数据库 (MongoDB Extended JSON) 迁移到 MySQL 8.0.12
 *
 * 用法:
 *   npm install mysql2
 *   node database/migrate.js
 *
 * 连接:
 *   Host: localhost:3308
 *   Database: cat
 *   User: root / Password: root
 */

const mysql = require('mysql2/promise');
const fs = require('fs');
const path = require('path');

// ====================== 配置 ======================
const DB_CONFIG = {
  host: 'localhost',
  port: 3308,
  user: 'root',
  password: 'root',
  database: 'cat',
  charset: 'utf8mb4',
  multipleStatements: true
};

const DATABASE_DIR = __dirname; // database 目录

// ====================== 工具函数 ======================

/**
 * 递归处理 MongoDB Extended JSON，将 $oid 和 $date 还原为普通值
 * - {"$oid":"xxx"} → "xxx"
 * - {"$date":"2025-05-27T01:00:00.041Z"} → "2025-05-27 01:00:00.041"
 * - [{"$oid":"xxx"}] → ["xxx"]
 */
function parseMongoValue(val) {
  if (val === null || val === undefined) return null;

  // 处理 $oid
  if (val.$oid) return val.$oid;

  // 处理 $date (返回 MySQL datetime 格式)
  if (val.$date) {
    const d = new Date(val.$date);
    return d.toISOString().replace('T', ' ').replace('Z', '').slice(0, 23);
  }

  // 处理数组
  if (Array.isArray(val)) {
    return val.map(item => parseMongoValue(item));
  }

  // 处理普通对象
  if (typeof val === 'object') {
    const result = {};
    for (const key of Object.keys(val)) {
      result[key] = parseMongoValue(val[key]);
    }
    return result;
  }

  return val;
}

/**
 * 读取 MongoDB Extended JSON 文件（每行一个 JSON 对象）
 */
function readJSONFile(filename) {
  const filePath = path.join(DATABASE_DIR, filename);
  if (!fs.existsSync(filePath)) {
    console.log(`  [跳过] 文件不存在: ${filename}`);
    return [];
  }

  const content = fs.readFileSync(filePath, 'utf-8').trim();
  if (!content) {
    console.log(`  [跳过] 文件为空: ${filename}`);
    return [];
  }

  const records = [];
  const lines = content.split('\n');
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed) continue;
    try {
      const obj = JSON.parse(trimmed);
      records.push(parseMongoValue(obj));
    } catch (err) {
      console.error(`  [错误] 解析 ${filename} 行失败:`, err.message);
    }
  }
  return records;
}

/**
 * 将对象转为 JSON 字符串 (用于 MySQL JSON 列)
 */
function toJSON(val) {
  if (val === null || val === undefined) return null;
  return JSON.stringify(val);
}

/**
 * 布尔值 → TINYINT(1)
 */
function toBool(val) {
  if (val === undefined || val === null) return null;
  return val ? 1 : 0;
}

// ====================== 迁移函数 ======================

async function migrateCats(conn) {
  console.log('\n[1/16] 迁移 cat 表...');
  const records = readJSONFile('cat.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO cat (
    cloud_id, _no, name, nickname, campus, area, birthday, gender, colour,
    characteristics, habit, tutorial, popularity, adopt, sterilized,
    missing, to_star, photo_count_best, photo_count_total, follow_count,
    relations, rating, mpcode, mphoto, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r._no, r.name, toJSON(r.nickname), r.campus, r.area,
    r.birthday, r.gender, r.colour, r.characteristics, r.habit, r.tutorial,
    r.popularity || 0, r.adopt || 0, toBool(r.sterilized),
    toBool(r.missing), toBool(r.to_star), r.photo_count_best || 0,
    r.photo_count_total || 0, r.followCount || 0,
    toJSON(r.relations), toJSON(r.rating), r.mpcode,
    r.mphoto || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateUsers(conn) {
  console.log('\n[2/16] 迁移 user 表...');
  const records = readJSONFile('user.json');
  if (records.length === 0) return;

  // 过滤空 openid，按 openid 去重：保留有更多信息的那条
  const seen = new Map();
  for (const r of records) {
    if (!r.openid) continue; // 跳过空 openid
    const existing = seen.get(r.openid);
    if (!existing) {
      seen.set(r.openid, r);
    } else {
      // 保留信息更全的记录
      const existScore = (existing.userInfo ? 3 : 0) + (existing.role || 0) + (existing.manager || 0) + (existing.followCats ? 1 : 0);
      const newScore = (r.userInfo ? 3 : 0) + (r.role || 0) + (r.manager || 0) + (r.followCats ? 1 : 0);
      if (newScore > existScore) {
        seen.set(r.openid, r);
      }
    }
  }
  const deduped = Array.from(seen.values());

  const sql = `INSERT INTO user (
    cloud_id, openid, role, manager, user_info, follow_cats, mdate
  ) VALUES ?`;

  const values = deduped.map(r => {
    return [
      r._id, r.openid, r.role || 0, r.manager || 0,
      r.userInfo ? toJSON(r.userInfo) : null,
      r.followCats ? toJSON(r.followCats) : null,
      r.mdate || null
    ];
  });

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条 (原始 ${records.length} 条, 去重 ${records.length - values.length} 条)`);
}

async function migratePhotos(conn) {
  console.log('\n[3/16] 迁移 photo 表...');
  const records = readJSONFile('photo.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO photo (
    cloud_id, cat_id, user_id, _openid, photo_id, photo_compressed,
    photo_watermark, verified, best, shooting_date, photographer,
    manager, like_count, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.cat_id, r.user_id, r._openid, r.photo_id, r.photo_compressed,
    r.photo_watermark, toBool(r.verified), toBool(r.best), r.shooting_date,
    r.photographer, r.manager, r.like_count || 0,
    r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateComments(conn) {
  console.log('\n[4/16] 迁移 comment 表...');
  const records = readJSONFile('comment.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO comment (
    cloud_id, cat_id, user_openid, _openid, content, paper_color,
    need_verify, deleted, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.cat_id, r.user_openid, r._openid, r.content,
    r.paper_color, toBool(r.needVerify), toBool(r.deleted),
    r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateFeedbacks(conn) {
  console.log('\n[5/16] 迁移 feedback 表...');
  const records = readJSONFile('feedback.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO feedback (
    cloud_id, openid, _openid, cat_id, open_date, feedback_info,
    contact_info, dealed, reply_info, reply_date, deal_date,
    repliable, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.openid, r._openid, r.cat_id || null,
    r.openDate || null, r.feedbackInfo || '',
    r.contactInfo || '', toBool(r.dealed),
    r.replyInfo || null, r.replyDate || null,
    r.dealDate || null, toBool(r.repliable),
    r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateInters(conn) {
  console.log('\n[6/16] 迁移 inter 表...');
  const records = readJSONFile('inter.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO inter (
    cloud_id, type, uid, item_id, _openid, count, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.type, r.uid, r.item_id, r._openid,
    r.count || 1, r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateBadges(conn) {
  console.log('\n[7/16] 迁移 badge 表...');
  const records = readJSONFile('badge.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO badge (
    cloud_id, badge_def_id, _openid, cat_id, acquire_time, given_time, reason
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.badgeDef, r._openid, r.catId || null,
    r.acquireTime || null, r.givenTime || null, r.reason
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateBadgeDefs(conn) {
  console.log('\n[8/16] 迁移 badge_def 表...');
  const records = readJSONFile('badge_def.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO badge_def (
    cloud_id, name, img, \`desc\`, level, rank_desc, _openid, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.name, r.img, r.desc, r.level, r.rankDesc,
    r._openid, r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateBadgeCodes(conn) {
  console.log('\n[9/16] 迁移 badge_code 表...');
  const records = readJSONFile('badge_code.json');
  if (records.length === 0) {
    console.log('  (表为空，跳过)');
    return;
  }

  const sql = `INSERT INTO badge_code (cloud_id) VALUES ?`;
  const values = records.map(r => [r._id]);
  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateBadgeRanks(conn) {
  console.log('\n[10/16] 迁移 badge_rank 表...');
  const records = readJSONFile('badge_rank.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO badge_rank (
    cloud_id, rank_data, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, toJSON(r.rankV2), r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migratePhotoRanks(conn) {
  console.log('\n[11/16] 迁移 photo_rank 表...');
  const records = readJSONFile('photo_rank.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO photo_rank (
    cloud_id, stat, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, toJSON(r.stat), r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateRatings(conn) {
  console.log('\n[12/16] 迁移 rating 表...');
  const records = readJSONFile('rating.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO rating (
    cloud_id, cat_id, _openid, r1, r2, r3, r4, r5, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.cat_id, r._openid,
    r.r1 || null, r.r2 || null, r.r3 || null, r.r4 || null, r.r5 || null,
    r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateRewards(conn) {
  console.log('\n[13/16] 迁移 reward 表...');
  const records = readJSONFile('reward.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO reward (
    cloud_id, record_date, records, _openid, create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.recordDate || null, r.records,
    r._openid, r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateNews(conn) {
  console.log('\n[14/16] 迁移 news 表...');
  const records = readJSONFile('news.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO news (
    cloud_id, user_nickname, title, main_content, cover_path, cover_path_id,
    photos_path, photos_path_id, class, set_news_modal, _openid, date,
    date_last_modify, openid_last_modify, user_nickname_last_modify,
    create_date, mdate
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.userNickname, r.title, r.mainContent,
    r.coverPath, r.coverPathId,
    toJSON(r.photosPath), toJSON(r.photosPathId),
    r.class, toBool(r.setNewsModal), r._openid,
    r.date || null, r.dateLastModify || null,
    r.openidLastModify || null, r.userNicknameLastModify || null,
    r.create_date || null, r.mdate || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateScience(conn) {
  console.log('\n[15/16] 迁移 science 表...');
  const records = readJSONFile('science.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO science (
    cloud_id, cate, question, answer
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.cate, r.question, r.answer
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

async function migrateVaccines(conn) {
  console.log('\n[16/16] 迁移 vaccine 表...');
  const records = readJSONFile('vaccine.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO vaccine (
    cloud_id, cat_id, vaccine_type, vaccine_date, expire_date,
    next_vaccine_date, location, remarks, created_by, created_at, updated_at
  ) VALUES ?`;

  const values = records.map(r => [
    r._id, r.cat_id, r.vaccine_type, r.vaccine_date,
    r.expire_date || '', r.next_vaccine_date || '',
    r.location || '', r.remarks || '',
    r.created_by || '', r.created_at || null, r.updated_at || null
  ]);

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

/**
 * 迁移 setting 表（特殊的 KV 结构）
 */
async function migrateSettings(conn) {
  console.log('\n[*] 迁移 setting 表...');
  const records = readJSONFile('setting.json');
  if (records.length === 0) return;

  const sql = `INSERT INTO setting (
    setting_key, setting_value, mdate
  ) VALUES ?`;

  const values = records.map(r => {
    // 把 _id 作为 setting_key，整个对象的其他字段作为 value
    const key = r._id;
    const value = { ...r };
    delete value._id;
    return [key, toJSON(value), r.mdate || null];
  });

  await conn.query(sql, [values]);
  console.log(`  完成: ${values.length} 条记录`);
}

// ====================== 验证函数 ======================

async function verifyMigration(conn) {
  console.log('\n========================================');
  console.log('数据验证');
  console.log('========================================');

  const tables = [
    'cat', 'user', 'photo', 'comment', 'feedback', 'inter',
    'badge', 'badge_def', 'badge_code', 'badge_rank',
    'photo_rank', 'rating', 'reward', 'news', 'science',
    'vaccine', 'setting'
  ];

  for (const table of tables) {
    try {
      const [rows] = await conn.query(`SELECT COUNT(*) AS cnt FROM \`${table}\``);
      console.log(`  ${table}: ${rows[0].cnt} 条记录`);
    } catch (err) {
      console.log(`  ${table}: 查询失败 - ${err.message}`);
    }
  }
}

// ====================== 主流程 ======================

async function main() {
  let conn;
  console.log('========================================');
  console.log('唐师猫谱 - 数据迁移脚本');
  console.log(`目标: ${DB_CONFIG.host}:${DB_CONFIG.port}/${DB_CONFIG.database}`);
  console.log('========================================');

  try {
    // 连接 MySQL
    conn = await mysql.createConnection(DB_CONFIG);
    console.log('MySQL 连接成功\n');

    // 执行 init_mysql.sql（确保表存在）
    const initSQL = fs.readFileSync(
      path.join(DATABASE_DIR, 'init_mysql.sql'), 'utf-8'
    );
    console.log('执行建表语句...');

    // 按语句分割执行
    const statements = initSQL
      .replace(/--.*$/gm, '')  // 去注释
      .split(';')
      .map(s => s.trim())
      .filter(s => s.length > 0);

    for (const stmt of statements) {
      if (stmt.startsWith('SELECT')) continue; // 跳过最后的 SELECT 提示
      if (stmt.startsWith('CREATE DATABASE') || stmt.startsWith('USE')) {
        // 数据库创建语句单独执行（不需要指定 database）
        const tempConn = await mysql.createConnection({
          host: DB_CONFIG.host,
          port: DB_CONFIG.port,
          user: DB_CONFIG.user,
          password: DB_CONFIG.password,
          charset: 'utf8mb4'
        });
        await tempConn.query(stmt);
        await tempConn.end();
      } else {
        try {
          await conn.query(stmt);
        } catch (err) {
          if (err.message.includes('already exists')) {
            // 表已存在，继续
          } else {
            throw err;
          }
        }
      }
    }
    console.log('建表完成');

    // 清空旧数据（按依赖倒序删除，避免外键问题）
    console.log('清空旧数据...');
    const truncateOrder = [
      'badge_rank', 'photo_rank', 'badge', 'badge_code', 'badge_def',
      'inter', 'vaccine', 'rating', 'reward', 'comment', 'feedback',
      'photo', 'news', 'science', 'cat', 'user', 'setting'
    ];
    await conn.query('SET FOREIGN_KEY_CHECKS = 0');
    for (const table of truncateOrder) {
      try {
        await conn.query(`TRUNCATE TABLE \`${table}\``);
      } catch (err) {
        // 忽略不存在的表
      }
    }
    await conn.query('SET FOREIGN_KEY_CHECKS = 1');
    console.log('旧数据已清空');

    // 开始迁移
    console.log('\n开始数据迁移...');

    // 先迁移被依赖的表
    await migrateCats(conn);
    await migrateUsers(conn);
    await migrateBadgeDefs(conn);

    // 迁移依赖表
    await migratePhotos(conn);
    await migrateComments(conn);
    await migrateFeedbacks(conn);
    await migrateInters(conn);
    await migrateBadges(conn);
    await migrateBadgeCodes(conn);
    await migrateBadgeRanks(conn);
    await migratePhotoRanks(conn);
    await migrateRatings(conn);
    await migrateRewards(conn);
    await migrateNews(conn);
    await migrateScience(conn);
    await migrateVaccines(conn);

    // 最后迁移 setting
    await migrateSettings(conn);

    // 验证
    await verifyMigration(conn);

    console.log('\n========================================');
    console.log('迁移完成！');
    console.log('========================================');

  } catch (err) {
    console.error('\n迁移失败:', err.message);
    console.error(err.stack);
    process.exit(1);
  } finally {
    if (conn) {
      await conn.end();
    }
  }
}

main();
