# Mini-Shopify

SYSC 4806 term project: a simplified Shopify built with Spring Boot, deployed on Azure.

Merchants create shops (name, description, categories/tags) and add products with a description, picture and inventory count. Customers search for shops by name or tag, browse a shop's catalog, add products to a cart and check out. Checkout is simulated, and a purchase can't exceed the available inventory.

**Live app:** https://mini-shopify-4806-fme9dbcfcmfjbuaw.norwayeast-01.azurewebsites.net/ (deployed from `main` by GitHub Actions)

**Kanban board:** https://github.com/users/gabrielbugarija/projects/1/views/1

## Tech stack

- Java, Spring Boot
- Spring Data JPA with Hibernate
- Thymeleaf 
- Maven, GitHub Actions, Azure App Service

## Running locally

**Prerequisites:** JDK 17+ and Maven 3.9+.

```bash
git clone https://github.com/gabrielbugarija/mini-shopify-4806.git
cd mini-shopify-4806
mvn spring-boot:run
```

Then open http://localhost:8080.

- **Shopper view:** http://localhost:8080/ (search shops and products, browse a shop, add products to the cart and check out). No account is needed to shop.
- **Merchant view:** http://localhost:8080/merchant (create shops, add products, delete your own shops). You must be signed in as a merchant: create an account at http://localhost:8080/register and choose **Sell (merchant)**, then log in. Each merchant only sees and manages the shops they created.

**Run the tests:** `mvn test` (the same tests run on every pull request in GitHub Actions)

**Database:** data is saved to an H2 file database in `$HOME/mini-shopify-data/`, so it persists between runs. If `HOME` isn't set (common on Windows outside Git Bash), the folder is created in the project directory instead. Delete that folder to start fresh. To inspect it, go to http://localhost:8080/h2-console and connect with:

| Field | Value |
|---|---|
| JDBC URL | `jdbc:h2:file:<that folder>/minishopify;AUTO_SERVER=TRUE` (e.g. `jdbc:h2:file:~/mini-shopify-data/minishopify;AUTO_SERVER=TRUE`) |
| User Name | `sa` |
| Password | *(blank)* |

**Troubleshooting:** shop names must be unique (ignoring case and surrounding spaces), and this is enforced by `src/main/resources/schema.sql` on every startup. If the app fails to start with an error mentioning `UX_SHOP_NAME`, your existing database has duplicate shop names from before this rule was added. Either delete the `mini-shopify-data` folder, or (with the app stopped, using a standalone H2 client) rename or delete the duplicate shops, then start the app again.

## Team

| Member | Student number |
|---|---|
| James Noel | 101306496 |
| Gabriel Bugarija | 101262776 |
| Yuvraj Bains | 101235916 |
| Declan Koster | 101301649 |
| Pranav Gupta | 101324143 |

## (Milestone 1)

- System contains a working front end for creating and viewing shops and products
- Working back end with persistence
- System tests creating and manipulating shops and persistence

## (Milestone 2)

- Increased system usability
- New useful features while maintaining clean code quality
- Search engine for shop browsing
- Separate interfaces for merchants and shoppers
- Merchants can add shops and products
- Added category tags to products which can be displayed on the product list and product details pages
- Unit and integration tests

## Current state (Milestone 3)

- Login authentication
- Allow for search with query typos (error distance)
- Add shopping carts for shoppers
- JavaScript frontend modifications
- Increased system usability
- New useful features while maintaining clean code quality
- Unit and integration tests

## High level - Domain model
<img width="1127" height="532" alt="image" src="https://github.com/user-attachments/assets/93dc0e40-affe-49b8-8453-7ee0e11d4fd4" />

## Database schema 
<img width="1145" height="834" alt="image" src="https://github.com/user-attachments/assets/ce5a8e8e-cd8b-476d-84fc-aabba31401e0" />

