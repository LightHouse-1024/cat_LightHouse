import { checkAuth } from "../../../utils/user";
import { db } from '../../../utils/request';
import { signCosUrl } from "../../../utils/common";
import { levelOrderMap } from "../../../utils/badge";
const app = getApp();
Page({

  /**
   * 页面的初始数据
   */
  data: {
  },

  /**
   * 生命周期函数--监听页面加载
   */
  async onLoad() {
    await checkAuth(this, 2)
  },

  async onShow() {
    await this.loadBadgeDefs();
  },

  async loadBadgeDefs() {
    const { result: badgeDefCount } = await db('count', 'badge_def', {});
    let badgeDefs = [];
    while (badgeDefs.length < badgeDefCount) {
      const { result: tmp } = await db('find', 'badge_def', {}, { skip: badgeDefs.length });
      badgeDefs = badgeDefs.concat(tmp);
    }

    // 获取现存数量
    const countPromises = badgeDefs.map(b => db('count', 'badge', { badgeDef: b._id }));
    const countResList = await Promise.all(countPromises);
    const badgeCount = countResList.map(r => r.result);

    // 签名 img 字段
    for (let i = 0; i < badgeDefs.length; i++) {
      // 记录数量
      badgeDefs[i].count = badgeCount[i];

      // 签名 img
      if (badgeDefs[i].img) {
        badgeDefs[i].img = await signCosUrl(badgeDefs[i].img);
      }
    }

    // 按等级排序 S-A-B-C
    badgeDefs.sort((a, b) => (levelOrderMap[a.level] ?? 99) - (levelOrderMap[b.level] ?? 99));

    // 格式化时间
    for (const b of badgeDefs) {
      b.create_date = this.formatDate(b.create_date);
      b.mdate = this.formatDate(b.mdate);
    }

    this.setData({
      badgeDefs: badgeDefs,
    });
  },

  // 新增
  onAdd() {
    wx.navigateTo({
      url: '/pages/manage/badgeDef/addBadgeDef/addBadgeDef',
    });
  },

  // 修改
  onEdit(e) {
    const { id } = e.currentTarget.dataset;
    wx.navigateTo({
      url: `/pages/manage/badgeDef/addBadgeDef/addBadgeDef?id=${id}`,
    });
  },

  // 徽章兑换码
  onBadgeCode() {
    wx.navigateTo({
      url: '/pages/manage/badgeCode/badgeCode',
    });
  },

  // 格式化时间为北京时间
  formatDate(dateStr) {
    if (!dateStr) return '-';
    const d = new Date(dateStr);
    const pad = n => String(n).padStart(2, '0');
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`;
  },
})
