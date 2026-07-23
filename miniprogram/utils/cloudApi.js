// 存放所有业务 API 调用，统一通过 Java 后端
const { post } = require('./request');
const { use_private_tencent_cos } = require('../config');

// 缓存 openid，避免重复请求
let _cachedOpenid = null;

/**
 * 登录 / 获取当前用户 openid
 * 首次调用时会通过 wx.login 获取 code，发送到后端换取 openid
 */
async function getCurrentUserOpenid() {
  if (_cachedOpenid) {
    return _cachedOpenid;
  }

  try {
    const token = wx.getStorageSync('token');
    if (token) {
      try {
        // 已登录，从后端获取用户信息
        const res = await post('/api/user/info');
        if (res && res.openid) {
          _cachedOpenid = res.openid;
          return _cachedOpenid;
        }
      } catch (e) {
        // token 可能过期，清除后重新登录
        console.log('getCurrentUserOpenid: token 无效，重新登录');
        wx.removeStorageSync('token');
      }
    }

    // 未登录或 token 过期，发起登录流程
    const code = (await wx.login()).code;
    const loginRes = await post('/api/auth/login', { code });
    if (loginRes && loginRes.token) {
      wx.setStorageSync('token', loginRes.token);
      _cachedOpenid = loginRes.openid;
      return _cachedOpenid;
    }
    return null;
  } catch (error) {
    console.log('getCurrentUserOpenid error:', error);
    return null;
  }
}

async function curdOp(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/curdOp', { ...options, openid });
}

async function userOp(options) {
  // 只在 options 中没有 openid 时才注入当前用户的 openid
  if (!options.openid) {
    options.openid = await getCurrentUserOpenid();
  }
  return await post('/api/action/userOp', options);
}

async function sendMsgV2(options) {
  return await post('/api/action/sendMsgV2', options);
}

async function getMpCode(options) {
  return await post('/api/action/getMpCode', {
    _id: options._id,
    scene: options.scene,
    page: options.page,
    width: 500,
    use_private_tencent_cos
  });
}

async function managePhoto(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/managePhoto', { ...options, openid });
}

async function getAllSci(options) {
  return await post('/api/action/getAllSci', options);
}

async function updateCat(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/updateCat', { ...options, openid });
}

async function contentSafeCheck(content, nickname) {
  const openid = await getCurrentUserOpenid();
  const res = await post('/api/action/commentCheck', { openid, content, nickname });

  const label_type = {
    100: '正常', 10001: '广告', 20001: '时政', 20002: '色情',
    20003: '辱骂', 20006: '违法犯罪', 20008: '欺诈',
    20012: '低俗', 20013: '版权', 21000: '其他',
  };

  if (res.errCode != 0 && res.errcode != 0) {
    return { title: '内容检测未通过', content: `接口访问错误，错误码${res.errcode}`, showCancel: false };
  }

  const label_code = res.result.label;
  if (label_code != 100) {
    return { title: '内容检测未通过', content: `涉及[${label_code}]${label_type[label_code]}内容，请修改嗷~~`, showCancel: false };
  }
  return;
}

async function getBadge(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/getBadge', { ...options, openid });
}

async function giveBadge(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/giveBadge', { ...options, openid });
}

async function genBadgeCode(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/genBadgeCode', { ...options, openid });
}

async function loadBadgeCode(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/curdOp', {
    ...options,
    openid,
    operation: 'read',
    collection: 'badge_code',
    where: options.where,
    skip: options.skip,
    limit: options.limit
  });
}

async function getUserStats(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/getUserStats', { ...options, openid });
}

async function updateCatRating(options) {
  return await post('/api/action/updateCatRating', options);
}

async function getCatStats(options) {
  return await post('/api/action/getCatStats', options);
}

async function updateFollowCats(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/updateFollowCats', { ...options, openid });
}

async function vaccineOp(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/vaccineOp', { ...options, openid });
}

async function catRelationOp(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/catRelationOp', { ...options, openid });
}

async function manageRelationRules(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/manageRelationRules', { ...options, openid });
}

async function initVaccineTypes(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/initVaccineTypes', { ...options, openid });
}

async function getURL(options) {
  const openid = await getCurrentUserOpenid();
  return await post('/api/action/getURL', { ...options, openid });
}

async function getTempCOS(options) {
  return await post('/api/action/getTempCOS', options);
}

module.exports = {
  curdOp,
  userOp,
  sendMsgV2,
  getMpCode,
  managePhoto,
  getAllSci,
  contentSafeCheck,
  updateCat,
  getBadge,
  giveBadge,
  genBadgeCode,
  loadBadgeCode,
  getUserStats,
  updateCatRating,
  getCatStats,
  updateFollowCats,
  vaccineOp,
  catRelationOp,
  manageRelationRules,
  initVaccineTypes,
  getURL,
  getTempCOS,
  getCurrentUserOpenid,
};
