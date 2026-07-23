import { signCosUrl } from './common'
import { db } from './request';

// 等级序
const levelOrderMap = {
  'S': 0,
  'A': 1,
  'B': 2,
  'C': 3,
}

async function loadBadgeDefMap() {
  let { result: badgeDefMap } = await db('find', 'badge_def', {})
  if (!badgeDefMap) {
    return;
  }

  // 超过100种徽章定义，需要分批获取
  if (badgeDefMap.length === 100) {
    let count = (await db('count', 'badge_def', {})).result;
    while (badgeDefMap.length < count) {
      let tmp = (await db('find', 'badge_def', {})).result;
      badgeDefMap = badgeDefMap.concat(tmp);
    }
  }

  // 对每个徽章定义的 img 字段进行签名处理
  for (let badgeDef of badgeDefMap) {
    if (badgeDef.img) {
      badgeDef.img = await signCosUrl(badgeDef.img);
    }
  }

  return badgeDefMap.reduce((badgeDefMap, badgeDef) => {
    badgeDefMap[badgeDef._id] = badgeDef;
    return badgeDefMap
  }, {});
}

async function loadUserBadge(openid, badgeDefMap, options) {
  const userBadges = (await db('find', 'badge', {
    _openid: openid,
    catId: null
  })).result;
  // 过滤掉已被赠送出去的勋章
  const filteredBadges = userBadges.filter(badge => !badge.given_time);
  const res = await mergeAndSortBadges(filteredBadges, badgeDefMap, options);
  return res;
}

async function loadCatBadge(catId) {
  const count = (await db('count', 'badge', { catId: catId })).result;
  let allBadges = [];
  while (allBadges.length < count) {
    const tmp = (await db('find', 'badge', {
      catId: catId,
    }, { skip: allBadges.length })).result;
    allBadges = allBadges.concat(tmp);
  }
  return allBadges;
}

// 按照等级排序，并统计Badge的个数
async function mergeAndSortBadges(badges, badgeDefMap, options) {
  if (!badges || !badgeDefMap) {
    return;
  }
  // 顺便统计0个的情况
  let userBadgesMap = {};
  for (const id in badgeDefMap) {
    const badgeDef = badgeDefMap[id];
    userBadgesMap[id] = {
      _id: badgeDef._id,
      img: badgeDef.img,
      name: badgeDef.name,
      desc: badgeDef.desc,
      level: badgeDef.level,
      count: 0,
    }
  }

  // 合并已有
  for (const badge of badges) {
    userBadgesMap[badge.badge_def_id].count++;
  }

  let mergedBadges = Object.values(userBadgesMap);
  mergedBadges.sort((a, b) => levelOrderMap[a.level] - levelOrderMap[b.level]);

  if (options && options.keepZero) {
    return mergedBadges;
  }

  const res = mergedBadges.filter((value) => value.count);
  return res;
}

// 按等级排序徽章定义
async function sortBadgeDef(badgeDefs) {
  badgeDefs.sort((a, b) => levelOrderMap[a.level] - levelOrderMap[b.level]);
  return badgeDefs;
}

export {
  levelOrderMap,
  loadBadgeDefMap,
  loadUserBadge,
  loadCatBadge,
  mergeAndSortBadges,
  sortBadgeDef,
}
