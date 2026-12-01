
## Sequence Diagram Flow /login
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Browser / Client
    participant Security as Spring Security Filter / Config
    participant View as login.html (Thymeleaf)
    participant Repo as UserRepository
    participant DB as Database (users)

    %% 1. แสดงหน้า Login
    Browser->>Security: GET /login
    Security-->>View: Render login.html (form#loginForm)
    View-->>Browser: Display username, password inputs & register link

    %% 2. ส่งข้อมูลเข้าสู่ระบบ
    Browser->>Security: POST /login (username, password, CSRF)
    Security->>Security: userDetailsService(username)
    Security->>Repo: findByUsername(username)
    Repo->>DB: SELECT * FROM users WHERE username = ?
    DB-->>Repo: User record (tacos.User)
    Repo-->>Security: UserDetails (ROLE_USER)
    Security->>Security: Verify password with BCryptPasswordEncoder

    alt Login Success
        Security->>Security: Set authenticated SecurityContext
        Security-->>Browser: Redirect 302 to /design
    else Login Failure
        Security-->>Browser: Redirect 302 to /login?error
        Browser->>Security: GET /login?error
        Security-->>View: Render login.html with error notice (.validationError)
        View-->>Browser: Display "Unable to login. Check your username and password."
    end
```

## Sequence Diagram Flow /register
```mermaid
sequenceDiagram
    autonumber
    actor Browser as Browser / Client
    participant Security as Spring Security Filter / Config
    participant Ctrl as Registration / Customer Controller
    participant View as Registration View (Thymeleaf)
    participant Encoder as PasswordEncoder (BCrypt)
    participant Repo as UserRepository
    participant DB as Database (users)

    %% 1. เปิดหน้าสมัครสมาชิก
    Browser->>Security: GET /register
    Security-->>Ctrl: Permit request (anyRequest().permitAll())
    Ctrl-->>View: Render registration view (form#registerForm)
    View-->>Browser: Display form fields (username, password, confirm, profile)

    %% 2. ส่งข้อมูลสมัครสมาชิก
    Browser->>Security: POST /register (user fields + CSRF)
    Security->>Security: Verify CSRF token
    Security-->>Ctrl: Forward POST /register
    Ctrl->>Encoder: encode(password)
    Encoder-->>Ctrl: Encoded password hash
    Ctrl->>Ctrl: Build User (tacos.User) with ROLE_USER
    Ctrl->>Repo: save(user)
    Repo->>DB: INSERT INTO users (...)
    DB-->>Repo: Saved User record
    Repo-->>Ctrl: Persisted User entity
    Ctrl-->>Browser: Redirect 302 to /login
    Browser->>Security: GET /login
    Security-->>View: Render login.html (form#loginForm)
    View-->>Browser: Display login form
```

## Sequence Diagram Flow /design

```mermaid
sequenceDiagram
    autonumber
    actor Browser as Browser / Client
    participant Security as Spring Security Filter / Config
    participant Ctrl as DesignTacoController
    participant View as design.html (Thymeleaf)
    participant IngRepo as IngredientRepository
    participant UserRepo as UserRepository
    participant DB as Database (Ingredient / TacoOrder / users)

    %% 1. เข้า /design แบบยังไม่ล็อกอิน
    Browser->>Security: GET /design (Unauthenticated)
    Security-->>Browser: Redirect 302 to /login

    %% 2. เข้า /design แบบล็อกอินแล้ว (ROLE_USER)
    Browser->>Security: GET /design (Authenticated ROLE_USER)
    Security-->>Ctrl: Forward GET /design
    Ctrl->>IngRepo: findAll()
    IngRepo->>DB: SELECT * FROM Ingredient
    DB-->>IngRepo: Ingredient records
    IngRepo-->>Ctrl: Iterable<Ingredient>
    Ctrl->>Ctrl: Group by Ingredient.Type (wrap, protein, veggies, cheese, sauce)
    Ctrl->>Ctrl: Init/get session model attributes (tacoOrder, taco)
    Ctrl->>UserRepo: findByUsername(principal.getName())
    UserRepo->>DB: SELECT * FROM users WHERE username = ?
    DB-->>UserRepo: User record
    UserRepo-->>Ctrl: User ("user" model attribute)
    Ctrl-->>View: Render "design" view
    View-->>Browser: Display tacoForm, ingredient groups & name input

    %% 3. เลือกวัตถุดิบและส่งฟอร์มออกแบบทาโก้
    Browser->>Security: POST /design (name, ingredients + CSRF)
    Security->>Security: Verify CSRF & ROLE_USER
    Security-->>Ctrl: Forward POST /design
    Ctrl->>IngRepo: findById(...) (during ingredient conversion)
    IngRepo->>DB: SELECT ingredient by id
    DB-->>IngRepo: Ingredient record
    IngRepo-->>Ctrl: Ingredient
    Ctrl->>Ctrl: Validate @Valid Taco (Errors)

    alt Validation Errors Exist
        Ctrl-->>View: Render "design" view with validation errors
        View-->>Browser: Display design form with errors
    else Valid Taco
        Ctrl->>Ctrl: tacoOrder.addTaco(taco) in @SessionAttributes("tacoOrder")
        Ctrl-->>Browser: Redirect 302 to /cart
        Browser->>Security: GET /cart (Authenticated ROLE_USER)
        Security-->>Browser: Render cart view with updated tacoOrder
    end
```

## Sequence Diagram ของ Flow /cart

```mermaid
sequenceDiagram
    autonumber
    actor Browser as Browser / Client
    participant Security as Spring Security Filter / Config
    participant Ctrl as CartController
    participant View as cart.html (Thymeleaf)
    participant Session as HTTP Session ("tacoOrder")

    %% 1. เข้า /cart แบบยังไม่ล็อกอิน
    Browser->>Security: GET /cart (Unauthenticated)
    Security-->>Browser: Redirect 302 to /login

    %% 2. ดูตะกร้าสินค้า (GET /cart)
    Browser->>Security: GET /cart (Authenticated ROLE_USER)
    Security-->>Ctrl: Forward GET /cart
    Ctrl->>Session: Get or init "tacoOrder" (@SessionAttributes)
    Session-->>Ctrl: TacoOrder instance
    Ctrl-->>View: Render "cart" view with model attribute "tacoOrder"
    View-->>Browser: Display cart items & total (or "Your cart is currently empty.")

    %% 3. ลบทาโก้ออกจากตะกร้า (POST /cart/remove)
    Browser->>Security: POST /cart/remove (index, CSRF)
    Security->>Security: Verify CSRF & ROLE_USER
    Security-->>Ctrl: Forward POST /cart/remove
    Ctrl->>Session: Resolve "tacoOrder"
    Session-->>Ctrl: TacoOrder instance
    Ctrl->>Ctrl: tacoOrder.removeTaco(index)
    Ctrl-->>Browser: Redirect 302 to /cart
    Browser->>Security: GET /cart (Authenticated ROLE_USER)
    Security-->>View: Render updated "cart" view
    View-->>Browser: Display updated cart
```

## Sequence Diagram ของ Flow /orders

```mermaid
sequenceDiagram
    autonumber
    actor Browser as Browser / Client
    participant Security as Spring Security Filter / Config
    participant Ctrl as OrderController
    participant View as orderForm.html (Thymeleaf)
    participant Session as HTTP Session ("tacoOrder")
    participant Repo as OrderRepository
    participant DB as Database (TacoOrder / users)

    %% 1. เปิดฟอร์มสั่งซื้อ (/orders/current)
    Browser->>Security: GET /orders/current (Authenticated ROLE_USER)
    Security-->>Ctrl: Forward GET /orders/current (@AuthenticationPrincipal User)
    Ctrl->>Session: Resolve "tacoOrder" (@SessionAttributes)
    Session-->>Ctrl: TacoOrder
    Ctrl->>Ctrl: Pre-fill empty deliveryName, street, city, state, zip from User
    Ctrl-->>View: Render "orderForm" view (form#orderForm)
    View-->>Browser: Display pre-filled order form

    %% 2. ส่งข้อมูลสั่งซื้อ (POST /orders)
    Browser->>Security: POST /orders (delivery & payment fields, CSRF)
    Security->>Security: Verify CSRF & ROLE_USER
    Security-->>Ctrl: Forward POST /orders (@Valid TacoOrder, Errors, SessionStatus, User)
    Ctrl->>Ctrl: Validate @Valid TacoOrder (Errors)

    alt Validation Errors Exist (Empty / Invalid Order Info)
        Ctrl-->>View: Render "orderForm" view with binding & validation errors (.validationError)
        View-->>Browser: Display validation error messages on order form
    else Valid Order
        Ctrl->>Ctrl: order.setUser(user)
        Ctrl->>Repo: save(order)
        Repo->>DB: INSERT INTO TacoOrder & linked tacos
        DB-->>Repo: Saved TacoOrder entity
        Repo-->>Ctrl: Persisted TacoOrder
        Ctrl->>Session: sessionStatus.setComplete() (clear session attributes)
        Ctrl-->>Browser: Redirect 302 to /
        Browser->>Security: GET /
        Security-->>View: Render "home" view
        View-->>Browser: Display home page ("Welcome to...")
    end
```

## Git repository workflow process

```mermaid
%%{init: {
  'theme': 'default',
  'sequence': {
    'actorFontSize': 28,
    'messageFontSize': 28,
    'noteFontSize': 28,
    'width': 220,
    'height': 65,
    'boxMargin': 15
  }
}}%%
sequenceDiagram
    autonumber
    actor Teacher as อาจารย์ (Teacher)
    participant Upstream as GitHub อาจารย์<br/>(hanattaw/isd-in-action)<br/>[upstream]
    participant Origin as GitHub นักเรียน<br/>(student/isd-in-action)<br/>[origin]
    participant Local as เครื่องของนักเรียน<br/>(Local Repository)
    actor Student as นักเรียน (Student)

    Note over Teacher, Student: ช่วงที่ 1: เริ่มต้นโปรเจกต์ พัฒนา Feature และเคลียร์ Branch
    Teacher->>Upstream: 1. Deploy / Push code เริ่มต้น (branch: main)
    Student->>Upstream: 2. กด Fork repository
    Upstream-->>Origin: คัดลอก repository ไปยังบัญชีนักเรียน (branch: main)
    Student->>Origin: 3. git clone (คัดลอกโปรเจกต์ลงเครื่อง)
    Origin-->>Local: สร้าง Local Repo (ตั้งค่า remote: origin)
    
    Student->>Local: 4. สร้างและย้ายไปที่ feature branch<br/>(git checkout -b feature/name)
    Note right of Student: พัฒนาโค้ดและ commit งาน<br/>ใน feature branch
    Student->>Local: 5. กลับไปที่ branch main และรวมโค้ด<br/>(git checkout main && git merge feature/name)
    Student->>Local: 6. ลบ feature branch ที่ merge แล้วออกจากเครื่อง<br/>(git branch -d feature/name)
    Student->>Origin: 7. git push origin main

    Note over Teacher, Student: ช่วงที่ 2: อาจารย์อัปเดตโค้ดใหม่ และนักเรียนดึงโค้ดมาทำงานต่อ
    Teacher->>Upstream: 8. เพิ่มโค้ดใหม่เข้า branch main
    
    rect rgb(240, 248, 255)
        Note over Local, Student: การซิงค์โค้ดจากอาจารย์ (Upstream Sync)
        Student->>Local: 9. เพิ่มลิงก์ repo อาจารย์ (ทำครั้งเดียว)<br/>git remote add upstream https://github.com/hanattaw/isd-in-action.git
        Student->>Local: 10. ตรวจสอบว่าอยู่ที่ branch main (git checkout main)
        Student->>Upstream: 11. ดึงโค้ดล่าสุดจากอาจารย์ (git pull upstream main)
        Upstream-->>Local: อัปเดต branch main ในเครื่องให้เป็นปัจจุบัน
        Student->>Origin: 12. (แนะนำ) อัปเดต GitHub ของตัวเองด้วย<br/>(git push origin main)
    end

    Student->>Local: 13. สร้าง feature branch ใหม่เพื่อทำงานต่อ<br/>(git checkout -b feature/next-task)
```