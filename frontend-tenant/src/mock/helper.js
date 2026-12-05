/** 模拟网络延迟，便于观察 loading 态 */
export const delay = (ms = 260) => new Promise((resolve) => setTimeout(resolve, ms))

/** 包装成与后端 Result<T> 一致的结构 */
export const ok = (data) => ({ code: 200, msg: 'ok', data })

/** 构造分页结构，与 MyBatis-Plus Page 一致 */
export const page = (records, { page: p = 1, size = 20 } = {}) => ({
  records,
  total: records.length,
  size,
  current: p,
  pages: Math.max(1, Math.ceil(records.length / size))
})

/** 统一 mock 响应：延迟 + 包装 */
export const respond = async (data, ms) => {
  await delay(ms)
  return ok(data)
}
