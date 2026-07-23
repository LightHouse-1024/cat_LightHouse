import { db } from '../../../utils/request';
import {
  deepcopy,
} from "../../../utils/utils";
import {
  getUser
} from "../../../utils/user";
import {
  getAvatar,
} from "../../../utils/cat";
import api from "../../../utils/cloudApi";
const app = getApp();
Page({

  /**
   * 页面的初始数据
   */
  jsData: {
    updatingFollowCats: false,
  },
  data: {
    followCount: 0,
  },

  /**
   * 生命周期函数--监听页面加载
   */
  async onLoad() {
    await this.loadUser();
    await this.loadFollowCats();
  },

  /**
   * 生命周期函数--监听页面初次渲染完成
   */
  onReady() {

  },

  /**
   * 生命周期函数--监听页面显示
   */
  onShow() {

  },

  /**
   * 生命周期函数--监听页面隐藏
   */
  onHide() {

  },

  /**
   * 生命周期函数--监听页面卸载
   */
  onUnload() {

  },

  /**
   * 页面相关事件处理函数--监听用户下拉动作
   */
  onPullDownRefresh() {

  },

  /**
   * 页面上拉触底事件的处理函数
   */
  onReachBottom() {

  },


  async loadUser() {
    var user = await getUser({
      nocache: true,
    });
    user = deepcopy(user);
    if (!user.userInfo) {
      user.userInfo = {};
    }
    this.setData({
      user,
    });
  },


  async loadFollowCats() {
    // 获取用户的关注列表（通过 Java 后端 API）
    const userInfo = await api.userOp({ op: 'get', openid: this.data.user.openid });
    if (!userInfo || !userInfo.followCats || userInfo.followCats.length === 0) {
      this.setData({ followCats: [], followCount: 0 });
      return;
    }
    const followCatIds = userInfo.followCats;

    console.log(followCatIds);

    // 加载猫猫的信息（通过 curdOp read）
    const followCats = await api.curdOp({
      operation: 'read',
      collection: 'cat',
      where: { _id: { $in: followCatIds } },
    }) || [];
    console.log(followCats);

    // 批量查询头像，减少数据库请求次数
    const avatars = await getAvatar(followCats.map(c => c._id));
    for (let i = 0; i < followCats.length; i++) {
      followCats[i].unfollowed = false;
      followCats[i].avatar = avatars[i];
    }
    this.setData({
      followCats,
      followCount: followCats.length,
    });
  },

  async doFollowCat(e) {
    if (this.jsData.updatingFollowCats) {
      return;
    }

    this.jsData.updatingFollowCats = true;

    let { unfollowed, catid, index } = e.currentTarget.dataset;
    let res = await api.updateFollowCats({
      updateCmd: unfollowed ? "add" : "del",
      catId: catid,
    });

    let { followCount } = this.data;
    followCount += unfollowed ? 1 : -1;

    this.setData({
      [`followCats[${index}].unfollowed`]: !unfollowed,
      followCount
    });

    wx.showToast({
      title: `${unfollowed ? "关注" : "取关"}${res ? "成功" : "失败"}`,
      icon: res ? "success" : "error"
    });
    this.jsData.updatingFollowCats = false;
  }
})