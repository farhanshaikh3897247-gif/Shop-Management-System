// ==========================================
// SHOP MANAGEMENT SYSTEM - SCRIPT
// ==========================================


// ==========================================
// LOGIN PROTECTION
// ==========================================

const protectedPages = [
    "index.html",
    "products.html",
    "sales.html",
    "customers.html",
    "inventory.html",
    "reports.html"
];

const currentPage = window.location.pathname.split("/").pop();

if (
    protectedPages.includes(currentPage) &&
    localStorage.getItem("isLoggedIn") !== "true"
) {
    window.location.href = "login.html";
}

// ==========================================
// ADMIN LOGIN
// ==========================================

const loginForm = document.getElementById("loginForm");

if (loginForm) {

    loginForm.addEventListener("submit", function (event) {

        event.preventDefault();

        const username =
            document.getElementById("username").value.trim();

        const password =
            document.getElementById("password").value.trim();

        const loginMessage =
            document.getElementById("loginMessage");


        // Admin Login Details

        if (username === "admin" && password === "admin123") {

            localStorage.setItem("isLoggedIn", "true");

            window.location.href = "index.html";

        } else {

            loginMessage.textContent =
                "Invalid username or password.";

        }

    });

}


// ==========================================
// LOGOUT
// ==========================================

document.addEventListener("DOMContentLoaded", function () {

    const logoutBtn = document.getElementById("logoutBtn");

    if (logoutBtn) {

        logoutBtn.addEventListener("click", function () {

            localStorage.removeItem("isLoggedIn");

            window.location.href = "login.html";

        });

    }

});



document.addEventListener("DOMContentLoaded", function () {

    // ==========================================
    // PRODUCTS
    // ==========================================

    // ==========================================
// PRODUCTS - POSTGRESQL BACKEND
// ==========================================

const API_URL = "http://localhost:8080/api/products";

const productName = document.getElementById("productName");
const productCategory = document.getElementById("productCategory");
const productPrice = document.getElementById("productPrice");
const productStock = document.getElementById("productStock");

const saveProductBtn = document.getElementById("saveProductBtn");
const productTableBody = document.getElementById("productTableBody");

const addProductBtn = document.getElementById("addProductBtn");
const productForm = document.getElementById("productForm");


// ==========================================
// SHOW PRODUCT FORM
// ==========================================

if (addProductBtn && productForm) {

    addProductBtn.addEventListener("click", function () {

        productForm.style.display = "block";

    });

}


// ==========================================
// LOAD PRODUCTS FROM POSTGRESQL
// ==========================================

async function displayProducts() {

    if (!productTableBody) return;

    try {

        const response = await fetch(API_URL);

        if (!response.ok) {
            throw new Error("Failed to load products");
        }

        const products = await response.json();

        productTableBody.innerHTML = "";


        products.forEach(function (product) {

            const row = document.createElement("tr");

            row.innerHTML = `
                <td>${product.name}</td>

                <td>${product.category}</td>

                <td>₹${product.price}</td>

                <td>${product.stock}</td>

                <td>

                    <button
                        type="button"
                        class="edit-btn"
                        data-id="${product.id}">
                        Edit
                    </button>

                    <button
                        type="button"
                        class="delete-btn"
                        data-id="${product.id}">
                        Delete
                    </button>

                </td>
            `;

            productTableBody.appendChild(row);

        });


    } catch (error) {

        console.error("Error loading products:", error);

        alert("Unable to load products from PostgreSQL.");

    }
}


// ==========================================
// ADD PRODUCT
// ==========================================

if (saveProductBtn) {

    saveProductBtn.addEventListener("click", async function () {

        const name =
            productName.value.trim();

        const category =
            productCategory.value.trim();

        const price =
            productPrice.value.trim();

        const stock =
            productStock.value.trim();


        // CHECK EMPTY FIELDS

        if (!name || !category || !price || !stock) {

            alert("Please fill all product details.");

            return;
        }


        try {

            const response = await fetch(API_URL, {

                method: "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify({

                    name: name,

                    category: category,

                    price: Number(price),

                    stock: Number(stock)

                })

            });


            const result =
                await response.json();


            if (!response.ok) {

                throw new Error(
                    result.error || "Failed to add product"
                );

            }


            alert("Product saved successfully!");


            // CLEAR FORM

            productName.value = "";

            productCategory.value = "";

            productPrice.value = "";

            productStock.value = "";


            // HIDE FORM

            if (productForm) {

                productForm.style.display = "none";

            }


            // REFRESH PRODUCT LIST

            displayProducts();


        } catch (error) {

            console.error("Error adding product:", error);

            alert("Unable to save product to PostgreSQL.");

        }

    });

}


// ==========================================
// EDIT + DELETE PRODUCT
// ==========================================

if (productTableBody) {

    productTableBody.addEventListener(
        "click",
        async function (event) {

            const button =
                event.target.closest("button");

            if (!button) return;


            const id =
                button.dataset.id;


            // ==================================
            // EDIT PRODUCT
            // ==================================

            if (button.classList.contains("edit-btn")) {

                try {

                    // GET CURRENT PRODUCT

                    const response =
                        await fetch(API_URL);

                    const products =
                        await response.json();


                    const product =
                        products.find(
                            p => String(p.id) === String(id)
                        );


                    if (!product) {

                        alert("Product not found.");

                        return;
                    }


                    const newName =
                        prompt(
                            "Enter product name:",
                            product.name
                        );


                    if (newName === null) return;


                    const newCategory =
                        prompt(
                            "Enter category:",
                            product.category
                        );


                    if (newCategory === null) return;


                    const newPrice =
                        prompt(
                            "Enter price:",
                            product.price
                        );


                    if (newPrice === null) return;


                    const newStock =
                        prompt(
                            "Enter stock:",
                            product.stock
                        );


                    if (newStock === null) return;


                    // UPDATE DATABASE

                    const updateResponse =
                        await fetch(
                            API_URL + "/" + id,
                            {

                                method: "PUT",

                                headers: {
                                    "Content-Type":
                                        "application/json"
                                },

                                body: JSON.stringify({

                                    name: newName.trim(),

                                    category: newCategory.trim(),

                                    price: Number(newPrice),

                                    stock: Number(newStock)

                                })

                            }
                        );


                    if (!updateResponse.ok) {

                        throw new Error(
                            "Update failed"
                        );

                    }


                    alert(
                        "Product updated successfully!"
                    );


                    displayProducts();


                } catch (error) {

                    console.error(
                        "Error updating product:",
                        error
                    );

                    alert(
                        "Unable to update product."
                    );

                }

            }


            // ==================================
            // DELETE PRODUCT
            // ==================================

            if (button.classList.contains("delete-btn")) {

                const answer =
                    confirm(
                        "Are you sure you want to delete this product?"
                    );


                if (!answer) return;


                try {

                    const response =
                        await fetch(
                            API_URL + "/" + id,
                            {
                                method: "DELETE"
                            }
                        );


                    if (!response.ok) {

                        throw new Error(
                            "Delete failed"
                        );

                    }


                    alert(
                        "Product deleted successfully!"
                    );


                    displayProducts();


                } catch (error) {

                    console.error(
                        "Error deleting product:",
                        error
                    );

                    alert(
                        "Unable to delete product."
                    );

                }

            }

        }
    );

}


// ==========================================
// LOAD PRODUCTS WHEN PAGE OPENS
// ==========================================

displayProducts();
    
            // ==========================================
// ==========================================
// SALES - POSTGRESQL BACKEND
// ==========================================

const SALES_API_URL = "http://localhost:8080/api/sales";

const addSaleBtn = document.getElementById("addSaleBtn");
const saleForm = document.getElementById("saleForm");
const saveSaleBtn = document.getElementById("saveSaleBtn");


// ==========================================
// OPEN SALE FORM
// ==========================================

if (addSaleBtn && saleForm) {

    addSaleBtn.addEventListener("click", function () {

        saleForm.style.display = "block";

    });

}


// ==========================================
// DISPLAY SALES
// ==========================================

async function displaySales() {

    const salesTableBody =
        document.getElementById("salesTableBody");

    if (!salesTableBody) {
        return;
    }

    try {

        const response =
            await fetch(SALES_API_URL);

        if (!response.ok) {
            throw new Error("Failed to load sales");
        }

        const sales =
            await response.json();

        salesTableBody.innerHTML = "";

        sales.forEach(function (sale) {

            const row =
                document.createElement("tr");

            const price =
                sale.quantity > 0
                    ? sale.total / sale.quantity
                    : 0;

            row.innerHTML = `
                <td>${sale.product}</td>

                <td>${sale.quantity}</td>

                <td>₹${price.toFixed(2)}</td>

                <td>₹${Number(sale.total).toFixed(2)}</td>

                <td>

                    <button
                        type="button"
                        class="edit-sale-btn"
                        data-id="${sale.id}">
                        Edit
                    </button>

                    <button
                        type="button"
                        class="delete-sale-btn"
                        data-id="${sale.id}">
                        Delete
                    </button>

                </td>
            `;

            salesTableBody.appendChild(row);

        });

    } catch (error) {

        console.error("Error loading sales:", error);

        alert("Unable to load sales from PostgreSQL.");

    }

}


// ==========================================
// SAVE SALE
// ==========================================

if (saveSaleBtn) {

    saveSaleBtn.addEventListener("click", async function () {

        const productInput =
            document.getElementById("saleProduct");

        const quantityInput =
            document.getElementById("saleQuantity");

        const priceInput =
            document.getElementById("salePrice");

        const product =
            productInput.value.trim();

        const quantity =
            Number(quantityInput.value);

        const price =
            Number(priceInput.value);


        if (product === "") {

            alert("Please enter product name");

            return;

        }


        if (quantity <= 0) {

            alert("Please enter valid quantity");

            return;

        }


        if (price <= 0) {

            alert("Please enter valid price");

            return;

        }


        try {

            const response =
                await fetch(SALES_API_URL, {

                    method: "POST",

                    headers: {
                        "Content-Type": "application/json"
                    },

                    body: JSON.stringify({

                        product: product,

                        quantity: quantity,

                        price: price

                    })

                });


            const result =
                await response.json();


            if (!response.ok) {

                throw new Error(
                    result.error || "Failed to save sale"
                );

            }


            alert("Sale saved successfully!");


            productInput.value = "";

            quantityInput.value = "";

            priceInput.value = "";


            if (saleForm) {

                saleForm.style.display = "none";

            }


            displaySales();


        } catch (error) {

            console.error(
                "Error saving sale:",
                error
            );

            alert(
                error.message ||
                "Unable to save sale to PostgreSQL."
            );

        }

    });

}


// ==========================================
// EDIT / DELETE SALES
// ==========================================

const salesTable =
    document.getElementById("salesTable");


if (salesTable) {

    salesTable.addEventListener(
        "click",
        async function (event) {

            const button =
                event.target.closest("button");

            if (!button) {
                return;
            }


            const id =
                button.getAttribute("data-id");


            // ==================================
            // DELETE SALE
            // ==================================

            if (
                button.classList.contains(
                    "delete-sale-btn"
                )
            ) {

                if (
                    !confirm(
                        "Are you sure you want to delete this sale?"
                    )
                ) {
                    return;
                }


                try {

                    const response =
                        await fetch(
                            SALES_API_URL + "/" + id,
                            {
                                method: "DELETE"
                            }
                        );


                    if (!response.ok) {

                        throw new Error(
                            "Delete failed"
                        );

                    }


                    alert(
                        "Sale deleted successfully!"
                    );


                    displaySales();


                } catch (error) {

                    console.error(
                        "Error deleting sale:",
                        error
                    );

                    alert(
                        "Unable to delete sale."
                    );

                }

            }


            // ==================================
            // EDIT SALE
            // ==================================

            if (
                button.classList.contains(
                    "edit-sale-btn"
                )
            ) {

                try {

                    const response =
                        await fetch(
                            SALES_API_URL
                        );

                    const sales =
                        await response.json();


                    const sale =
                        sales.find(
                            function (s) {
                                return String(s.id) === String(id);
                            }
                        );


                    if (!sale) {

                        alert(
                            "Sale not found."
                        );

                        return;

                    }


                    const newProduct =
                        prompt(
                            "Enter product name:",
                            sale.product
                        );


                    if (newProduct === null) {
                        return;
                    }


                    const newQuantity =
                        prompt(
                            "Enter quantity:",
                            sale.quantity
                        );


                    if (newQuantity === null) {
                        return;
                    }


                    const currentPrice =
                        sale.quantity > 0
                            ? sale.total / sale.quantity
                            : 0;


                    const newPrice =
                        prompt(
                            "Enter price:",
                            currentPrice
                        );


                    if (newPrice === null) {
                        return;
                    }


                    const quantity =
                        Number(newQuantity);

                    const price =
                        Number(newPrice);


                    if (
                        newProduct.trim() === "" ||
                        quantity <= 0 ||
                        price <= 0
                    ) {

                        alert(
                            "Please enter valid details!"
                        );

                        return;

                    }


                    const updateResponse =
                        await fetch(
                            SALES_API_URL + "/" + id,
                            {

                                method: "PUT",

                                headers: {
                                    "Content-Type":
                                        "application/json"
                                },

                                body: JSON.stringify({

                                    product:
                                        newProduct.trim(),

                                    quantity:
                                        quantity,

                                    price:
                                        price

                                })

                            }
                        );


                    const result =
                        await updateResponse.json();


                    if (!updateResponse.ok) {

                        throw new Error(
                            result.error ||
                            "Update failed"
                        );

                    }


                    alert(
                        "Sale updated successfully!"
                    );


                    displaySales();


                } catch (error) {

                    console.error(
                        "Error updating sale:",
                        error
                    );

                    alert(
                        error.message ||
                        "Unable to update sale."
                    );

                }

            }

        }
    );

}


// ==========================================
// LOAD SALES WHEN PAGE OPENS
// ==========================================

displaySales();

    // ==========================================
    // ==========================================
    //

// ==========================================
// CUSTOMERS - POSTGRESQL
// ==========================================

const CUSTOMER_API_URL = "http://localhost:8080/api/customers";

const addCustomerBtn =
    document.getElementById("addCustomerBtn");

const customerForm =
    document.getElementById("customerForm");

const saveCustomerBtn =
    document.getElementById("saveCustomerBtn");


// ==========================================
// OPEN CUSTOMER FORM
// ==========================================

if (addCustomerBtn && customerForm) {

    addCustomerBtn.addEventListener("click", function () {

        customerForm.style.display = "block";

    });

}


// ==========================================
// SAVE CUSTOMER
// ==========================================

if (saveCustomerBtn) {

    saveCustomerBtn.addEventListener("click", async function () {

        const name =
            document.getElementById("custName").value.trim();

        const phone =
            document.getElementById("custPhone").value.trim();

        const address =
            document.getElementById("custAddress").value.trim();


        if (!name || !phone || !address) {

            alert("Please fill all fields");

            return;
        }


        try {

            const response = await fetch(CUSTOMER_API_URL, {

                method: "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify({

                    name: name,
                    phone: phone,
                    email: "",
                    address: address

                })

            });


            if (!response.ok) {

                throw new Error("Failed to save customer");

            }


            document.getElementById("custName").value = "";
            document.getElementById("custPhone").value = "";
            document.getElementById("custAddress").value = "";

            customerForm.style.display = "none";

            await displayCustomers();

            alert("Customer added successfully!");

        }

        catch (error) {

            console.error(error);

            alert("Unable to save customer to PostgreSQL.");

        }

    });

}


// ==========================================
// DISPLAY CUSTOMERS
// ==========================================

async function displayCustomers() {

    const customerTable =
        document.getElementById("customerTable");

    if (!customerTable) {
        return;
    }


    try {

        const response =
            await fetch(CUSTOMER_API_URL);


        if (!response.ok) {

            throw new Error("Failed to load customers");

        }


        const customers =
            await response.json();


        customerTable.innerHTML = "";


        customers.forEach(function (customer) {

            const row =
                document.createElement("tr");


            row.innerHTML = `

                <td>${customer.name}</td>

                <td>${customer.phone}</td>

                <td>${customer.address || ""}</td>

                <td>

                    <button
                        type="button"
                        class="edit-customer-btn"
                        data-id="${customer.id}">
                        Edit
                    </button>

                    <button
                        type="button"
                        class="delete-customer-btn"
                        data-id="${customer.id}">
                        Delete
                    </button>

                </td>

            `;


            customerTable.appendChild(row);

        });

    }

    catch (error) {

        console.error(error);

        customerTable.innerHTML = `
            <tr>
                <td colspan="4">
                    Unable to load customers from PostgreSQL
                </td>
            </tr>
        `;

    }

}


// ==========================================
// EDIT / DELETE CUSTOMERS
// ==========================================

const customerTableElement =
    document.getElementById("customerTableElement");


if (customerTableElement) {

    customerTableElement.addEventListener("click", async function (event) {

        const button =
            event.target.closest("button");


        if (!button) {
            return;
        }


        const customerId =
            button.getAttribute("data-id");


        // ==================================
        // DELETE CUSTOMER
        // ==================================

        if (
            button.classList.contains(
                "delete-customer-btn"
            )
        ) {

            const confirmDelete =
                confirm(
                    "Are you sure you want to delete this customer?"
                );


            if (!confirmDelete) {
                return;
            }


            try {

                const response =
                    await fetch(
                        `${CUSTOMER_API_URL}/${customerId}`,
                        {
                            method: "DELETE"
                        }
                    );


                if (!response.ok) {

                    throw new Error("Delete failed");

                }


                await displayCustomers();

                alert("Customer deleted successfully!");

            }

            catch (error) {

                console.error(error);

                alert("Unable to delete customer.");

            }

        }


        // ==================================
        // EDIT CUSTOMER
        // ==================================

        if (
            button.classList.contains(
                "edit-customer-btn"
            )
        ) {

            try {

                const response =
                    await fetch(CUSTOMER_API_URL);


                const customers =
                    await response.json();


                const customer =
                    customers.find(
                        c => String(c.id) === String(customerId)
                    );


                if (!customer) {

                    alert("Customer not found.");

                    return;

                }


                const name =
                    prompt(
                        "Enter customer name:",
                        customer.name
                    );


                if (name === null) {
                    return;
                }


                const phone =
                    prompt(
                        "Enter phone number:",
                        customer.phone
                    );


                if (phone === null) {
                    return;
                }


                const address =
                    prompt(
                        "Enter address:",
                        customer.address || ""
                    );


                if (address === null) {
                    return;
                }


                if (
                    name.trim() === "" ||
                    phone.trim() === "" ||
                    address.trim() === ""
                ) {

                    alert("Please enter valid details!");

                    return;

                }


                const updateResponse =
                    await fetch(
                        `${CUSTOMER_API_URL}/${customerId}`,
                        {

                            method: "PUT",

                            headers: {
                                "Content-Type": "application/json"
                            },

                            body: JSON.stringify({

                                name: name.trim(),
                                phone: phone.trim(),
                                email: customer.email || "",
                                address: address.trim()

                            })

                        }
                    );


                if (!updateResponse.ok) {

                    throw new Error("Update failed");

                }


                await displayCustomers();

                alert("Customer updated successfully!");

            }

            catch (error) {

                console.error(error);

                alert("Unable to update customer.");

            }

        }

    });

}


// ==========================================
// LOAD CUSTOMERS WHEN PAGE OPENS
// ==========================================

displayCustomers();



    // ==========================================
// INVENTORY
// ==========================================

// ==========================================
// INVENTORY
// ==========================================

const inventoryTable =
    document.getElementById("inventoryTable");

if (inventoryTable) {

    function displayInventory() {

        const products =
            JSON.parse(localStorage.getItem("products")) || [];

        inventoryTable.innerHTML = "";

        let totalProducts = products.length;
        let lowStock = 0;
        let outStock = 0;
        let totalUnits = 0;

        products.forEach(function (product, index) {

            const stock = Number(product.stock);

            totalUnits += stock;

            let status = "In Stock";

            if (stock === 0) {
                status = "Out of Stock";
                outStock++;
            }
            else if (stock <= 10) {
                status = "Low Stock";
                lowStock++;
            }

            const row = document.createElement("tr");

            row.innerHTML = `
                <td>${product.name}</td>
                <td>${product.category}</td>
                <td>₹${product.price}</td>
                <td>${product.stock}</td>
                <td>${status}</td>

                <td>
                    <button type="button"
                            class="edit-inventory-btn"
                            data-index="${index}">
                        Edit
                    </button>

                    <button type="button"
                            class="delete-inventory-btn"
                            data-index="${index}">
                        Delete
                    </button>
                </td>
            `;

            inventoryTable.appendChild(row);

        });

        document.getElementById("totalProducts").textContent =
            totalProducts;

        document.getElementById("lowStock").textContent =
            lowStock;

        document.getElementById("outStock").textContent =
            outStock;

        document.getElementById("totalUnits").textContent =
            totalUnits;
    }


    // ==========================================
    // EDIT / DELETE INVENTORY
    // ==========================================

    inventoryTable.addEventListener("click", function (event) {

        const button = event.target.closest("button");

        if (!button) {
            return;
        }

        const index =
            Number(button.dataset.index);

        let products =
            JSON.parse(localStorage.getItem("products")) || [];


        // EDIT

        if (button.classList.contains("edit-inventory-btn")) {

            const product = products[index];

            if (!product) {
                return;
            }

            const newStock = prompt(
                "Enter new stock quantity:",
                product.stock
            );

            if (newStock === null) {
                return;
            }

            if (
                newStock.trim() === "" ||
                Number(newStock) < 0
            ) {
                alert("Please enter valid stock!");
                return;
            }

            product.stock = newStock.trim();

            localStorage.setItem(
                "products",
                JSON.stringify(products)
            );

            displayInventory();

            alert("Inventory updated successfully!");
        }


        // DELETE

        if (button.classList.contains("delete-inventory-btn")) {

            const product = products[index];

            if (!product) {
                return;
            }

            if (!confirm("Delete " + product.name + "?")) {
                return;
            }

            products.splice(index, 1);

            localStorage.setItem(
                "products",
                JSON.stringify(products)
            );

            displayInventory();

            alert("Product deleted successfully!");
        }

    });


    // LOAD INVENTORY

    displayInventory();

// ==========================================
// LOAD INVENTORY
// ==========================================

displayInventory();
}


// ==========================================
// REPORTS
// ==========================================

function displayReports() {

    const sales =
        JSON.parse(localStorage.getItem("sales")) || [];

    const products =
        JSON.parse(localStorage.getItem("products")) || [];

    const customers =
        JSON.parse(localStorage.getItem("customers")) || [];

    let totalSales = 0;

    sales.forEach(function (sale) {
        totalSales += Number(sale.total) || 0;
    });

    document.getElementById("reportSales").textContent =
        "₹" + totalSales;

    document.getElementById("reportOrders").textContent =
        sales.length;

    document.getElementById("reportProducts").textContent =
        products.length;

    document.getElementById("reportCustomers").textContent =
        customers.length;

    const reportSalesTable =
        document.getElementById("reportSalesTable");

    if (!reportSalesTable) {
        return;
    }

    reportSalesTable.innerHTML = "";

    sales.forEach(function (sale) {

        const row = document.createElement("tr");

        row.innerHTML = `
            <td>${sale.product}</td>
            <td>${sale.quantity}</td>
            <td>₹${sale.price}</td>
            <td>₹${sale.total}</td>
        `;

        reportSalesTable.appendChild(row);

    });
}


// ==========================================
// LOAD REPORTS
// ==========================================

if (document.getElementById("reportSales")) {
    displayReports();
}


// ==========================================
// END OF SCRIPT
// ==========================================

// ==========================================
// DASHBOARD
// ==========================================

function displayDashboard() {

    // Get saved data
    const products =
        JSON.parse(localStorage.getItem("products")) || [];

    const sales =
        JSON.parse(localStorage.getItem("sales")) || [];

    const customers =
        JSON.parse(localStorage.getItem("customers")) || [];


    // ==========================================
    // TOTAL SALES
    // ==========================================

    let totalSales = 0;

    sales.forEach(function (sale) {

        totalSales += Number(sale.total) || 0;

    });


    document.getElementById("dashboardSales").textContent =
        "₹" + totalSales;


    // ==========================================
    // TOTAL PRODUCTS
    // ==========================================

    document.getElementById("dashboardProducts").textContent =
        products.length;


    // ==========================================
    // TOTAL STOCK
    // ==========================================

    let totalStock = 0;

    products.forEach(function (product) {

        totalStock += Number(product.stock) || 0;

    });


    document.getElementById("dashboardStock").textContent =
        totalStock;


    // ==========================================
    // TOTAL CUSTOMERS
    // ==========================================

    document.getElementById("dashboardCustomers").textContent =
        customers.length;


    // ==========================================
    // RECENT SALES
    // ==========================================

    const dashboardSalesTable =
        document.getElementById("dashboardSalesTable");


    if (!dashboardSalesTable) {
        return;
    }


    dashboardSalesTable.innerHTML = "";


    // Show latest 5 sales
    const recentSales = sales.slice(-5).reverse();


    recentSales.forEach(function (sale) {

        const row = document.createElement("tr");


        row.innerHTML = `
            <td>${sale.product}</td>
            <td>${sale.quantity}</td>
            <td>₹${sale.total}</td>
        `;


        dashboardSalesTable.appendChild(row);

    });

}


// ==========================================
// LOAD DASHBOARD
// ==========================================

if (document.getElementById("dashboardSales")) {

    displayDashboard();

}


});

// report code//

const REPORT_PRODUCTS_API = "http://localhost:8080/api/products";
const REPORT_SALES_API = "http://localhost:8080/api/sales";
const REPORT_CUSTOMERS_API = "http://localhost:8080/api/customers";

async function loadReports() {
const salesTable = document.getElementById("reportSalesTable");

if (!salesTable) return;

try {
    const [productsResponse, salesResponse, customersResponse] =
        await Promise.all([
            fetch(REPORT_PRODUCTS_API),
            fetch(REPORT_SALES_API),
            fetch(REPORT_CUSTOMERS_API)
        ]);

    if (!productsResponse.ok || !salesResponse.ok || !customersResponse.ok) {
        throw new Error("Unable to fetch report data");
    }

    const products = await productsResponse.json();
    const sales = await salesResponse.json();
    const customers = await customersResponse.json();

    // Total sales amount and total orders
    const totalSales = sales.reduce(
        (sum, sale) => sum + Number(sale.total || sale.total_amount || 0),
        0
    );

    document.getElementById("reportSales").textContent =
        "₹" + totalSales.toFixed(2);

    document.getElementById("reportOrders").textContent =
        sales.length;

    document.getElementById("reportProducts").textContent =
        products.length;

    document.getElementById("reportCustomers").textContent =
        customers.length;

    // Sales report table
    salesTable.innerHTML = "";

    if (sales.length === 0) {
        salesTable.innerHTML =
            '<tr><td colspan="4">No sales records found.</td></tr>';
        return;
    }

    sales.forEach(function (sale) {
        const product = products.find(
            p => Number(p.id) === Number(sale.product_id)
        );

        const quantity = Number(sale.quantity || 0);
        const total = Number(sale.total || sale.total_amount || 0);
        const price = quantity > 0 ? total / quantity : Number(product?.price || 0);

        const row = document.createElement("tr");

        const productCell = document.createElement("td");
        productCell.textContent =
            sale.product_name || sale.product || product?.name || "Product #" + sale.product_id;

        const quantityCell = document.createElement("td");
        quantityCell.textContent = quantity;

        const priceCell = document.createElement("td");
        priceCell.textContent = "₹" + price.toFixed(2);

        const totalCell = document.createElement("td");
        totalCell.textContent = "₹" + total.toFixed(2);

        row.append(productCell, quantityCell, priceCell, totalCell);
        salesTable.appendChild(row);
    });

} catch (error) {
    console.error("Reports error:", error);

    salesTable.innerHTML =
        '<tr><td colspan="4">Unable to load reports. Check that the Java server is running.</td></tr>';
}

}

loadReports();
    
