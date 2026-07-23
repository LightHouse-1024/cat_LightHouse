/**
 * 统一请求工具 —— 所有请求通过 Java 后端统一入口
 * 
 * 用法：
 *   const { get, post, put, del } = require('../../utils/request');
 *   const res = await post('/api/db', { action: 'find', collection: 'cat', query: {...} });
 *   const res = await get('/api/cat/list', { page: 1 });
 */

const { base_url } = require('../config');

// 请求超时时间（毫秒）
const TIMEOUT = 15000;

/**
 * 发起请求
 * @param {string} method  - GET | POST | PUT | DELETE
 * @param {string} url     - API 路径，如 '/api/db'
 * @param {object} data    - 请求体 / query 参数
 * @param {object} options - 额外配置 { header, noAuth }
 * @returns {Promise<any>}
 */
function request(method, url, data = {}, options = {}) {
  const fullUrl = `${base_url}${url}`;

  const header = {
    'content-type': 'application/json',
    ...(options.header || {})
  };

  // 如果有 token，自动附带
  const token = wx.getStorageSync('token');
  if (token) {
    header['Authorization'] = `Bearer ${token}`;
  }

  return new Promise((resolve, reject) => {
    const isGet = method === 'GET';

    wx.request({
      url: fullUrl,
      method: method,
      header: header,
      data: isGet ? undefined : data,
      dataType: 'json',
      timeout: TIMEOUT,
      success(res) {
        const { statusCode, data: resData } = res;

        if (statusCode >= 200 && statusCode < 300) {
          // 后端统一返回格式：{ code: 0, data: ..., msg: '...' }
          if (resData && resData.code !== undefined) {
            if (resData.code === 0) {
              resolve(resData.data !== undefined ? resData.data : resData);
            } else {
              // 业务错误
              handleBusinessError(resData);
              reject(resData);
            }
          } else {
            // 非标准格式，直接返回
            resolve(resData);
          }
        } else if (statusCode === 401) {
          // token 过期，清理并提示
          wx.removeStorageSync('token');
          wx.showToast({ title: '登录已过期，请重新进入', icon: 'none' });
          reject({ code: 401, msg: '未授权' });
        } else {
          wx.showToast({ title: `请求失败 (${statusCode})`, icon: 'none' });
          reject({ code: statusCode, msg: `HTTP ${statusCode}` });
        }
      },
      fail(err) {
        console.error(`[request] ${method} ${url} 失败:`, err);
        wx.showToast({ title: '网络请求失败', icon: 'none' });
        reject(err);
      }
    });
  });
}

/**
 * 业务错误处理（可由上层覆盖）
 */
function handleBusinessError(resData) {
  console.warn('[request] 业务错误:', resData.code, resData.msg);
  // 默认不弹 toast，由调用方自行处理
}

module.exports = {
  get: (url, data, options) => request('GET', url, data, options),
  post: (url, data, options) => request('POST', url, data, options),
  put: (url, data, options) => request('PUT', url, data, options),
  del: (url, data, options) => request('DELETE', url, data, options),

  /**
   * 数据库操作 —— POST /api/db
   * @param {string} action     - find | findOne | count | aggregate | add | update | delete
   * @param {string} collection - 集合名称
   * @param {object} query      - 查询条件
   * @param {object} opts       - 选项 (projection, sort, skip, limit, fields 等)
   */
  async db(action, collection, query = {}, opts = {}) {
    const data = await request('POST', '/api/db', { action, collection, query, ...opts });
    // 兼容原有的 { result: ... } 解构方式
    return { result: data };
  },

  /**
   * 业务操作 —— POST /api/action/{name}
   * @param {string} actionName - 操作名（如 curdOp, sendMsgV2 等）
   * @param {object} data       - 参数
   */
  action(actionName, data = {}) {
    return request('POST', `/api/action/${actionName}`, data);
  },

  /**
   * 文件上传
   * @param {string} filePath  - 本地文件路径
   * @param {string} cloudPath - 云端存储路径
   * @param {object} extra     - 额外参数
   */
  upload(filePath, cloudPath, extra = {}) {
    const token = wx.getStorageSync('token');
    const header = {};
    if (token) {
      header['Authorization'] = `Bearer ${token}`;
    }

    return new Promise((resolve, reject) => {
      wx.uploadFile({
        url: `${base_url}/api/upload`,
        filePath: filePath,
        name: 'file',
        formData: {
          cloudPath,
          ...extra
        },
        header: header,
        timeout: 60000,
        success(res) {
          try {
            const data = JSON.parse(res.data);
            if (data.code === 0) {
              resolve(data.data);
            } else {
              reject(data);
            }
          } catch {
            reject({ msg: '解析响应失败' });
          }
        },
        fail(err) {
          console.error('[request] upload 失败:', err);
          reject(err);
        }
      });
    });
  }
};
