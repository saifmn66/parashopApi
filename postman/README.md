# ParaShop Postman Folder

Import these two files into Postman (**Import → Files**):

1. `ParaShop.postman_collection.json` — all ParaShop endpoints organized into folders (`Auth`, `Admin Dashboard & Management`, `Products`, `Categories`, `Subcategories`, `Users`, `Baskets`, `Orders`, `Customers`, `Inventories`, `Notifications`, `Actuator`).
2. `ParaShop.postman_environment.json` — local environment variables (`baseUrl`, `keycloakUrl`, `realm`, `clientId`, `clientSecret`, `username`, `password`, `token`, and IDs).

## Quick Start

1. Select the **ParaShop Local** environment in Postman (top-right dropdown).
2. Fill in `clientId`, `clientSecret` (if confidential client), `username`, and `password`.
3. Run **0. Auth (Keycloak) → Get Token (Password Grant)**. The test script automatically saves `access_token` into `{{token}}`, which all other requests inherit as `Authorization: Bearer {{token}}`.
