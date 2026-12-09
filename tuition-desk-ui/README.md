# TuitionDesk Frontend

A modern Angular web application for managing student registrations, fee payments, and generating reports for a tuition management system.

## Table of Contents

- [Overview](#overview)
- [Technology Stack](#technology-stack)
- [Prerequisites](#prerequisites)
- [Project Structure](#project-structure)
- [Setup and Installation](#setup-and-installation)
- [Running the Application](#running-the-application)
- [Development](#development)
- [Components](#components)
- [Services](#services)
- [Build for Production](#build-for-production)
- [Troubleshooting](#troubleshooting)

## Overview

This is the frontend application for the TuitionDesk. It provides a user-friendly interface for:

- **Student Management**: Register new students, view student lists, and manage student information
- **Fee Payment Management**: Record monthly fee payments with receipt tracking
- **Reports**: View payment status reports and monthly collection summaries

The application communicates with the Spring Boot backend API running on `http://localhost:8080`.

## Technology Stack

- **Angular**: 18.x
- **TypeScript**: 5.5+
- **RxJS**: For reactive programming
- **Angular Material**: UI component library (installed but can be extended)
- **CSS3**: For styling
- **Angular Router**: For navigation
- **Angular Forms**: Reactive forms for data input

## Prerequisites

Before you begin, ensure you have the following installed:

- **Node.js**: 18.x or higher
  - Check installation: `node --version`
  - Download from: https://nodejs.org/

- **npm**: 9.x or higher (comes with Node.js)
  - Check installation: `npm --version`

- **Angular CLI**: Latest version
  - Install globally: `npm install -g @angular/cli`
  - Check installation: `ng version`

- **Backend API**: The Spring Boot backend should be running on `http://localhost:8080`

## Project Structure

```
tuition-desk-ui/
├── src/
│   ├── app/
│   │   ├── components/
│   │   │   ├── student/
│   │   │   │   ├── student-list/
│   │   │   │   ├── student-form/
│   │   │   │   └── student-detail/
│   │   │   ├── fee-payment/
│   │   │   │   ├── fee-payment-list/
│   │   │   │   └── fee-payment-form/
│   │   │   └── reports/
│   │   │       └── reports-dashboard/
│   │   ├── services/
│   │   │   ├── student.service.ts
│   │   │   ├── fee-payment.service.ts
│   │   │   └── report.service.ts
│   │   ├── models/
│   │   │   ├── student.model.ts
│   │   │   ├── fee-payment.model.ts
│   │   │   └── report.model.ts
│   │   ├── app.component.ts
│   │   ├── app.component.html
│   │   ├── app.component.css
│   │   ├── app.config.ts
│   │   └── app.routes.ts
│   ├── assets/
│   ├── index.html
│   ├── main.ts
│   └── styles.css
├── angular.json
├── package.json
├── tsconfig.json
└── README.md
```

## Setup and Installation

### 1. Navigate to the Project Directory

```bash
cd tuition-desk-ui
```

### 2. Install Dependencies

```bash
npm install
```

This will install all required packages including:

- Angular core libraries
- Angular Material
- RxJS
- And other dependencies listed in `package.json`

### 3. Verify Installation

After installation, you should see:

- `node_modules/` folder created
- No errors in the terminal

## Running the Application

### Development Server

Start the development server:

```bash
ng serve
```

Or using npm:

```bash
npm start
```

The application will start and be available at: **http://localhost:4200**

The development server supports:

- **Hot Module Replacement (HMR)**: Changes reflect immediately
- **Auto-reload**: Browser refreshes on file changes
- **Source maps**: For debugging

### Accessing the Application

1. Open your browser
2. Navigate to: `http://localhost:4200`
3. You should see the TuitionDesk Management application

### Verify Backend Connection

Before using the application, ensure:

1. Backend API is running on `http://localhost:8080`
2. Backend is accessible (test: `http://localhost:8080/api/students`)

## Development

### Adding New Components

Generate a new component:

```bash
ng generate component components/my-component
```

Or shorthand:

```bash
ng g c components/my-component
```

### Adding New Services

Generate a new service:

```bash
ng generate service services/my-service
```

### Code Structure

- **Components**: Presentational and container components
- **Services**: Business logic and API calls
- **Models**: TypeScript interfaces for type safety
- **Routes**: Defined in `app.routes.ts`

### Styling

- Component-specific styles in `.component.css` files
- Global styles in `src/styles.css`
- Angular Material theme can be customized

## Components

### Student Components

#### Student List Component

- **Path**: `/students`
- **Features**:
  - Display all students in a table
  - Navigate to student details
  - Delete students
  - Link to registration form

#### Student Form Component

- **Path**: `/students/new`
- **Features**:
  - Registration form with validation
  - Required and optional fields
  - Form submission handling
  - Redirect after successful registration

#### Student Detail Component

- **Path**: `/students/:id`
- **Features**:
  - Display complete student information
  - Show payment history for the student
  - Navigate back to list

### Fee Payment Components

#### Fee Payment List Component

- **Path**: `/fees`
- **Features**:
  - Display all fee payments
  - Show receipt numbers, amounts, dates
  - Delete payments
  - Link to payment form

#### Fee Payment Form Component

- **Path**: `/fees/new`
- **Features**:
  - Record new fee payment
  - Select student from dropdown
  - Payment method selection
  - Month/year specification
  - Receipt number auto-generation

### Reports Components

#### Reports Dashboard Component

- **Path**: `/reports`
- **Features**:
  - Payment Status Report
  - Monthly Collection Report
  - Date/month filters
  - Summary cards and breakdowns

## Services

### Student Service (`student.service.ts`)

Methods:

- `registerStudent(student: Student): Observable<Student>`
- `getAllStudents(): Observable<Student[]>`
- `getStudentById(id: number): Observable<Student>`
- `getActiveStudents(): Observable<Student[]>`
- `updateStudent(id: number, student: Student): Observable<Student>`
- `deleteStudent(id: number): Observable<void>`

### Fee Payment Service (`fee-payment.service.ts`)

Methods:

- `recordPayment(payment: FeePayment): Observable<FeePayment>`
- `getAllPayments(): Observable<FeePayment[]>`
- `getPaymentsByStudentId(studentId: number): Observable<FeePayment[]>`
- `getPaymentById(id: number): Observable<FeePayment>`
- `updatePayment(id: number, payment: FeePayment): Observable<FeePayment>`
- `deletePayment(id: number): Observable<void>`

### Report Service (`report.service.ts`)

Methods:

- `getPaymentStatusReport(month?: string, year?: number): Observable<PaymentStatusReport[]>`
- `getMonthlyCollectionReport(month?: string, year?: number): Observable<MonthlyCollectionReport>`
- `getStudentHistory(studentId: number): Observable<FeePayment[]>`
- `getFinancialSummary(startDate: string, endDate: string): Observable<MonthlyCollectionReport>`

## Models

### Student Model

```typescript
interface Student {
  id?: number;
  fullName: string;
  dateOfBirth?: string;
  gender?: string;
  parentName?: string;
  contactNumber?: string;
  email?: string;
  address?: string;
  classGrade?: string;
  registrationDate?: string;
  status?: string;
}
```

### Fee Payment Model

```typescript
interface FeePayment {
  id?: number;
  studentId: number;
  studentName?: string;
  amountPaid: number;
  paymentDate: string;
  paymentMonth?: string;
  paymentYear?: number;
  paymentMethod?: string;
  receiptNumber?: string;
  notes?: string;
  createdDate?: string;
}
```

## Routing

Routes are defined in `app.routes.ts`:

```typescript
/                    → Redirects to /students
/students            → Student List
/students/new        → Student Registration Form
/students/:id        → Student Detail View
/fees                → Fee Payment List
/fees/new            → Fee Payment Form
/reports             → Reports Dashboard
```

## Build for Production

### Create Production Build

```bash
ng build
```

This creates an optimized production build in the `dist/` folder.

### Build with Specific Configuration

```bash
ng build --configuration production
```

### Output

The build output will be in `dist/tuition-desk-ui/`:

- Optimized and minified JavaScript
- Optimized CSS
- Bundled and tree-shaken code
- Production-ready assets

### Deploying

You can deploy the contents of `dist/tuition-desk-ui/` to:

- **Static hosting**: Netlify, Vercel, GitHub Pages
- **Web servers**: Apache, Nginx
- **CDN**: CloudFront, CloudFlare

**Important**: Update the API URL in services if deploying to production:

```typescript
// In service files, update:
private apiUrl = 'http://localhost:8080/api/students';
// To your production backend URL
```

## Configuration

### API Base URL

The API base URL is configured in each service file:

```typescript
// student.service.ts
private apiUrl = 'http://localhost:8080/api/students';

// fee-payment.service.ts
private apiUrl = 'http://localhost:8080/api/fees';

// report.service.ts
private apiUrl = 'http://localhost:8080/api/reports';
```

For different environments, consider using Angular's environment files:

- `src/environments/environment.ts` (development)
- `src/environments/environment.prod.ts` (production)

### Port Configuration

Change the development server port in `angular.json`:

```json
"serve": {
  "options": {
    "port": 4201
  }
}
```

Or specify when running:

```bash
ng serve --port 4201
```

## Troubleshooting

### Port Already in Use

If port 4200 is already in use:

```bash
# Use a different port
ng serve --port 4201
```

### Module Not Found Errors

Clear cache and reinstall:

```bash
rm -rf node_modules package-lock.json
npm install
```

### CORS Errors

If you see CORS errors:

1. Ensure backend is running
2. Check backend CORS configuration allows `http://localhost:4200`
3. Verify API URLs in service files

### Build Errors

1. Clear Angular cache:

   ```bash
   ng cache clean
   ```

2. Delete `dist` and `node_modules`:

   ```bash
   rm -rf dist node_modules
   npm install
   ```

3. Update Angular CLI:

   ```bash
   npm install -g @angular/cli@latest
   ```

### TypeScript Errors

- Ensure all imports are correct
- Check model interfaces match backend DTOs
- Verify service methods return correct types

### Backend Connection Issues

1. Verify backend is running: `http://localhost:8080/api/students`
2. Check browser console for specific errors
3. Verify network tab in browser DevTools
4. Ensure no firewall blocking connections

## Development Tips

1. **Browser DevTools**: Use Angular DevTools extension for debugging
2. **Console Logging**: Use `console.log()` for debugging (remove in production)
3. **RxJS Operators**: Learn RxJS operators like `map`, `catchError`, `switchMap`
4. **Form Validation**: Leverage Angular reactive forms validation
5. **Type Safety**: Use TypeScript interfaces for all data models

## Testing

### Unit Testing

Run unit tests:

```bash
ng test
```

### E2E Testing

Run end-to-end tests (if configured):

```bash
ng e2e
```

## Browser Support

- Chrome (latest)
- Firefox (latest)
- Safari (latest)
- Edge (latest)

## Additional Resources

- [Angular Documentation](https://angular.dev)
- [Angular Material](https://material.angular.io)
- [RxJS Documentation](https://rxjs.dev)
- [TypeScript Handbook](https://www.typescriptlang.org/docs/)

## License

This project is created for educational/demonstration purposes.
