
# SmartVision – AI-Based Road Issue Detection & Reporting System

## Project Overview
SmartVision is an Android application designed to identify road-related problems using Artificial Intelligence and allow users to submit reports for tracking and management.

The application uses a trained TensorFlow Lite image classification model to classify road images into four categories: Pothole, Crack, Garbage, and Normal.

## Project Objectives
- Detect road-related issues using AI.
- Allow users to capture or select images.
- Generate issue predictions and severity levels.
- Save reports with date, time, and available GPS location.
- Provide report history and status tracking.
- Display report statistics through a dashboard.

## Features

### 1. User Authentication
- Firebase Authentication
- Login and signup functionality
- User-specific reports

### 2. AI Image Classification
- Image input from Camera or Gallery
- TensorFlow Lite model integration
- Classification into:
    - Pothole
    - Crack
    - Garbage
    - Normal
- Confidence score for predictions

### 3. Severity Classification
Severity is determined using prediction confidence:
- High: Above 90%
- Medium: 70% to 90%
- Low: Below 70%

### 4. Report Management
- Save detected issues
- Store report information in Cloud Firestore
- Save report images in app internal storage
- Record date and time
- Save GPS coordinates when available
- Default report status: Pending
- Prevent duplicate image reports
- Delete reports with confirmation
- Delete associated local report images

### 5. Report History
- View submitted reports
- Display issue type, severity, confidence, and date
- Update report status:
    - Pending
    - In Progress
    - Resolved
- Delete reports

### 6. Dashboard
- Total reports
- Pending reports
- In Progress reports
- Resolved reports
- Most common issue
- Report status pie chart
- Issue type bar chart
- Loading indicator and retry support

## Technologies Used
- Java
- Android Studio
- XML Layouts
- Firebase Authentication
- Cloud Firestore
- TensorFlow Lite
- MobileNetV2
- Android Camera and Gallery APIs
- Fused Location Provider
- MPAndroidChart
- Git and GitHub

## AI Model
SmartVision uses a trained MobileNetV2-based image classification model exported in TensorFlow Lite format.

Model file:
`SmartVision_model.tflite`

Labels file:
`labels.txt`

Supported classes:
- Crack
- Garbage
- Normal
- Pothole

## Application Workflow
1. User logs in.
2. User selects or captures a road image.
3. AI model analyzes the image.
4. Application displays the predicted issue and confidence.
5. Severity is determined.
6. User saves the report.
7. Report details are stored in Firestore.
8. Report appears in History.
9. User can update its status or delete it.
10. Dashboard displays report statistics.

## Testing
The following application features have been tested:
- Authentication and navigation
- Camera and Gallery image selection
- AI image prediction
- Report saving
- Duplicate image report prevention
- GPS location handling
- Report history loading
- Report status updates
- Report deletion
- Local report image deletion
- Dashboard statistics refresh
- Dashboard charts
- Offline handling and retry

## Future Improvements
- Road issue detection using object detection
- Web-based administration panel
- Map-based report visualization
- Notifications for report status changes
- Improved AI model accuracy
- More road issue categories

## Project Purpose
SmartVision aims to support road issue identification and reporting through AI-powered mobile technology.
