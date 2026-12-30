# REST API quick reference
Base URL: http://localhost:8080/api (or http://localhost:3000/api). JSON, bearer JWT for protected endpoints. The services generate OpenAPI v3 via springdoc at /v3/api-docs inside each service. No external swagger exposure by gateway; use Docker network or port-forward a service for development.

| Method | Path | Access | Input / output |
|---|---|---|---|
| POST | /auth/register | public | email, password (10+ chars), name → tokens |
| POST | /auth/login | public | email, password → tokens |
| POST | /auth/refresh | public | refreshToken → rotated tokens |
| POST | /users/logout | user | refreshToken |
| GET/PUT | /users/me | user | profile / name |
| GET/POST | /users/addresses | user | label, line, city, postalCode |
| DELETE | /users/addresses/{id} | user | remove own address |
| GET | /products | public | q, category, page, size, sort (name, price-asc, price-desc) |
| GET | /products/{id} | public | product |
| GET | /categories | public | category counts |
| GET/POST | /products/{id}/reviews | public/user | rating, comment |
| GET/PUT | /cart | user | list / productId, quantity |
| DELETE | /cart/{id} | user | remove line |
| DELETE | /cart | user | clear |
| GET | /wishlist | user | list |
| PUT/DELETE | /wishlist/{id} | user | add/remove |
| POST | /orders | user | Idempotency-Key header, items, address, paymentMode |
| GET | /orders | user | page |
| GET | /orders/{id} | user | order and lines |
| GET | /payments/{id} | user | own payment outcome |
| GET | /notifications | user | list |
| PUT | /notifications/{id}/read | user | mark read |
| GET/POST | /admin/products | admin | q,page,size / name,category,description,price,image,active |
| PUT/DELETE | /admin/products/{id} | admin | update / deactivate |
| GET/PUT | /admin/inventory | admin | low,page,size / productId,available |
| GET | /admin/orders | admin | status,page |
| PUT | /admin/orders/{id}/status | admin | SHIPPED or DELIVERED |
| GET | /admin/customers | admin | q,page,size |
| GET | /admin/analytics | admin | summary and daily revenue |
