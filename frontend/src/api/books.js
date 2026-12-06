import http from './http'

// 获取所有图书
export const getAllBooks = () => {
  return http.get('/books')
}

// 根据ID获取图书
export const getBookById = (id) => {
  return http.get(`/books/${id}`)
}

// 创建图书（需要 ROLE_ADMIN 权限）
export const createBook = (data) => {
  return http.post('/books', data)
}

// 更新图书
export const updateBookById = (id, data) => {
  return http.put(`/books/${id}`, data)
}

// 删除图书（需要 book:delete 权限）
export const deleteBookById = (id) => {
  return http.delete(`/books/${id}`)
}

// 根据名称搜索图书（模糊搜索）
export const searchBooksByName = (name) => {
  return http.get('/books/name', {
    params: {
      name: name
    }
  })
}
