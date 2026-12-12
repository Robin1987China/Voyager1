import request from './config'

export interface NotificationItem {
  id: string
  type: string
  level: string
  title: string
  content?: string
  link?: string
  readFlag: number
  createdAt: number
}

export function listNotifications(params?: Record<string, unknown>) {
  return request({ url: '/notification/list', method: 'post', data: params || {} })
}

export function unreadCount() {
  return request({ url: '/notification/unread-count', method: 'get' })
}

export function readNotifications(ids: string[]) {
  return request({ url: '/notification/read', method: 'post', data: ids })
}

export function readAllNotifications() {
  return request({ url: '/notification/read-all', method: 'post' })
}
