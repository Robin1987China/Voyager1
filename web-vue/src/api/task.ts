import request from './config'

export interface AsyncTask {
  id: string
  type: string
  title: string
  status: string
  progress: number
  error?: string
  result?: string
  createdAt: number
  updatedAt: number
}

export function listTasks(params?: Record<string, unknown>) {
  return request({ url: '/task/list', method: 'post', data: params || {} })
}

export function getTask(id: string) {
  return request({ url: `/task/${id}`, method: 'post' })
}

export function cancelTask(id: string) {
  return request({ url: `/task/${id}/cancel`, method: 'post' })
}

export function upgradePreflight(nodeIds: string[]) {
  return request({
    url: '/system/upgrade/preflight',
    method: 'post',
    data: nodeIds,
    headers: { 'Content-Type': 'application/json' }
  })
}

export function executeUpgrade(nodeIds: string[], protocol: string) {
  return request({
    url: '/system/upgrade/execute',
    method: 'post',
    data: { nodeIds, protocol },
    headers: { 'Content-Type': 'application/json' }
  })
}
