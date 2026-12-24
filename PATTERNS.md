# Паттерны проектирования

В системе сохранены восемь паттернов, но их классы распределены по микросервисам вместе с соответствующей бизнес-ответственностью.

| Паттерн | Класс | Модуль и назначение |
|---|---|---|
| Builder | `claims-service/src/main/java/com/warranty/claims_service/patterns/ClaimBuilder.java` | Пошагово создаёт `ClaimEntity` и проверяет наличие товара, неисправности и результата гарантийной проверки. |
| Factory Method | `notification-service/src/main/java/com/warranty/notification_service/patterns/creational/NotificationSenderFactory.java` | Создаёт отправитель Email, SMS или Push и добавляет декоратор аудита. |
| Adapter | `document-service/src/main/java/com/warranty/document_service/storage/DocumentStorage.java` | Адаптирует локальную файловую систему к операциям `store`, `load` и `delete`. |
| Decorator | `notification-service/src/main/java/com/warranty/notification_service/patterns/structural/NotificationSender.java` | `AuditedNotificationSender` добавляет протоколирование без изменения логики отправителя. |
| Facade | `api-gateway/src/main/java/com/warranty/api_gateway/patterns/structural/ClaimWorkflowFacade.java` | Скрывает от веб-контроллера детали удалённого вызова Claims Service. Ремонтный кейс автоматически не создаётся: это делает инженер отдельным действием. |
| Strategy | `notification-service/src/main/java/com/warranty/notification_service/patterns/behavioral/NotificationContentRenderer.java` | Выбирает формирование текста по каналу; SMS ограничивается 160 символами. |
| Observer | `claims-service/src/main/java/com/warranty/claims_service/service/ClaimEventPublisher.java` и `notification-service/src/main/java/com/warranty/notification_service/service/NotificationEventListener.java` | Claims публикует `claim.status_changed` в RabbitMQ, а Notification обрабатывает событие асинхронно. Сбой уведомления не откатывает заявку. |
| Chain of Responsibility | `warranty-service/src/main/java/com/warranty/warranty_service/patterns/behavioral/WarrantyCheckChain.java` | Последовательно проверяет срок гарантии, исключения и формирует итоговое решение. |

DTO и событие находятся в модуле `contracts`, поэтому сервисы используют единый формат API без совместного владения JPA-сущностями или таблицами.
