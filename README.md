# SmartVision – AI-Based Road Issue Detection & Reporting System

## 1. Project Overview

SmartVision is an AI-based Android application designed to identify road-related problems and garbage through image classification.

The application allows users to capture an image using the camera or select an image from the gallery. The AI model analyzes the image and classifies it into one of four categories:

- Pothole
- Crack
- Garbage
- Normal

After classification, the application displays the prediction and confidence score. It also calculates a severity level and allows users to save reports with available GPS location, date, and time.

Firebase is used for user authentication and cloud-based report management.

## 2. Project Objectives

- Identify road-related problems using Artificial Intelligence.
- Classify images into four predefined categories.
- Calculate severity based on prediction confidence.
- Save reports with available GPS coordinates.
- Maintain report history.
- Allow users to update report statuses.
- Display report statistics through a dashboard.

## 3. Main Features

### 3.1 User Authentication
- Firebase Authentication
- User login and signup
- User-specific report management

### 3.2 AI Image Classification
- Image selection from Camera or Gallery
- TensorFlow Lite model integration
- Four classification categories:
  - Pothole
  - Crack
  - Garbage
  - Normal
- Prediction confidence score

### 3.3 Severity Classification

The application calculates severity based on the AI prediction confidence:

- High: Above 90%
- Medium: 70% to 90%
- Low: Below 70%
- Normal: Not Applicable

Note: Severity is calculated by the application using the confidence score. It is not a separate AI model prediction.

### 3.4 Report Management
- Save AI-generated reports.
- Store report information in Cloud Firestore.
- Save report images in app internal storage.
- Record date and time.
- Save GPS coordinates when available.
- Assign Pending status by default.
- Prevent duplicate image reports.
- Delete reports after confirmation.
- Delete associated local image files.

### 3.5 Report History

Users can:
- View their submitted reports.
- View issue type and severity.
- View prediction confidence.
- View report date and time.
- Update report status.
- Delete their own reports.

Available statuses:
- Pending
- In Progress
- Resolved

### 3.6 Dashboard

The dashboard displays:
- Total Reports
- Pending Reports
- In Progress Reports
- Resolved Reports
- Most Common Issue
- Report Status Pie Chart
- Issue Type Bar Chart

It also includes loading indicators and retry support.

## 4. AI Model and Training

SmartVision uses a trained image classification model based on the MobileNetV2 architecture.

### 4.1 Model Architecture
- Base Architecture: MobileNetV2
- Learning Approach: Transfer Learning
- Framework: TensorFlow / Keras
- Deployment Format: TensorFlow Lite
- Input Image Size: 224 × 224 pixels
- Input Channels: RGB (3 channels)

### 4.2 Dataset and Classes

The model is designed to classify images into four categories:

1. Crack
2. Garbage
3. Normal
4. Pothole

The dataset was organized into training, validation, and testing subsets.

Class weights were used during training to help address class imbalance.

### 4.3 Model Training

The model training process included:
- Image preprocessing
- Data augmentation
- Transfer learning using MobileNetV2
- Class weighting
- Training and validation
- Model checkpointing
- Early stopping
- Learning rate reduction

### 4.4 TensorFlow Lite Integration

After training, the model was exported into TensorFlow Lite format for Android integration.

Model file:

`SmartVision_model.tflite`

Labels file:

`labels.txt`

Both files are stored in the Android application's assets folder.

The Android application uses the TensorFlow Lite Interpreter to process images and generate predictions.

### 4.5 Prediction Process

1. User selects or captures an image.
2. The image is converted into the required input format.
3. The TensorFlow Lite model processes the image.
4. The model generates class scores.
5. The application selects the predicted class.
6. The confidence score is displayed.
7. Severity is calculated using the confidence score.

Note: Confidence score represents the model's score for its predicted class. It does not guarantee that the prediction is correct.

## 5. Technologies Used

- Java
- Android Studio
- XML Layouts
- TensorFlow
- Keras
- MobileNetV2
- TensorFlow Lite
- Firebase Authentication
- Cloud Firestore
- Android Camera and Gallery APIs
- Fused Location Provider
- MPAndroidChart
- Git
- GitHub
- Google Colab

## 6. Application Workflow

1. User opens the application.
2. User logs in or creates an account.
3. User selects an image from Camera or Gallery.
4. The AI model analyzes the image.
5. The predicted category and confidence are displayed.
6. The application calculates severity.
7. Available GPS coordinates and date/time are collected.
8. User saves the report.
9. Report information is stored in Cloud Firestore.
10. The report appears in History.
11. User can update the status or delete the report.
12. Dashboard displays updated statistics.

## 7. Database Management

Cloud Firestore is used to store report information.

The reports collection contains information such as:

- User ID
- Issue Type
- Confidence
- Severity
- Image Local Path
- Date and Time
- Status
- Latitude
- Longitude
- Location Availability
- Creation Timestamp
- Image Hash

Firebase Authentication identifies users, while Firestore Security Rules restrict report access to their owners.

## 8. Image Storage

Report images are saved in the application's internal storage.

Firestore stores the local image path along with report information.

Firebase Storage is not included in the current implementation.

## 9. Security

- Firebase Authentication is used for user identity.
- Reports are associated with the logged-in user's UID.
- Firestore rules restrict users to their own reports.
- Report deletion includes an ownership check.
- Duplicate image reports are checked using SHA-256 image hashes.

## 10. Testing

The following application features have been tested:

- User login and signup
- Camera and Gallery image selection
- AI image prediction
- Confidence score display
- Severity calculation
- Report saving
- Duplicate image prevention
- GPS permission and location handling
- Report history loading
- Date and time display
- Report status updates
- Report deletion
- Local image deletion
- Dashboard statistics
- Dashboard charts
- Offline handling and retry

## 11. Limitations

- The model supports only four predefined categories.
- Prediction quality depends on image quality and training data.
- Confidence scores do not guarantee prediction correctness.
- GPS location may not always be available.
- Firebase cloud operations require internet connectivity.
- Report images are stored locally on the device.
- The current application does not include a web-based administration panel.

## 12. Future Improvements

- Improve AI model performance using additional training data.
- Add more road-related problem categories.
- Implement object detection.
- Add Firebase Storage for cloud image storage.
- Develop a web-based administration panel.
- Add map-based report visualization.
- Implement notifications for report status changes.

## 13. Project Purpose

SmartVision aims to support road issue identification and reporting through Artificial Intelligence