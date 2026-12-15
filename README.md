# LMV Task · Адресна книга

Мінімалістична настільна адресна книга на **JavaFX**. Для контакту є лише два поля: **ім’я та телефон**. Пошук працює під час введення, а кнопки редагування й видалення з’являються після вибору рядка.

[**Завантажити DMG для Mac (Apple Silicon)**](https://github.com/Hulkovskyi/LMV-Task/releases/download/v1.0.5/Contact-Ledger-1.0.5-mac-arm64.dmg) · [Реліз 1.0.5](https://github.com/Hulkovskyi/LMV-Task/releases/tag/v1.0.5)

![Головне вікно адресної книги з порожнім списком контактів](docs/interface.png)

## Встановлення на Mac

1. Завантаж файл `Contact-Ledger-1.0.5-mac-arm64.dmg`.
2. Відкрий його й перетягни **Contact Ledger** у **Програми**.
3. Запусти **Contact Ledger** із папки **Програми**.

Збірка для Mac з Apple Silicon. Java вже входить до комплекту. Збірка не нотаризована Apple.

## Запуск із коду

Потрібні **JDK 21 або новіша** та **Maven**. В IntelliJ IDEA відкрий `pom.xml` як Maven-проєкт або виконай у терміналі:

```sh
mvn javafx:run
```

Перевірка: `mvn test`.

## Як влаштований проєкт

| Файл | Що містить |
| --- | --- |
| [`address-book.fxml`](src/main/resources/address-book.fxml) | Пошук і таблиця контактів |
| [`contact-form.fxml`](src/main/resources/contact-form.fxml) | Форма додавання та редагування |
| [`delete-contact.fxml`](src/main/resources/delete-contact.fxml) | Підтвердження видалення |
| [`ledger.css`](src/main/resources/ledger.css) | Кольори та оформлення |
| [`src/main/java`](src/main/java/ua/contactledger) | Запуск, логіка та локальне збереження |

Контакти зберігаються лише на комп’ютері в `~/.contact-ledger/contacts.tsv`. У вихідному коді та DMG немає контактів.
