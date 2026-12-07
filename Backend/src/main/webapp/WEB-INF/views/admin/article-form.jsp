<%@ page language="java" contentType="text/html; charset=UTF-8" pageEncoding="UTF-8"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<jsp:include page="/WEB-INF/views/common/header.jsp">
    <jsp:param name="pageTitle" value="${article != null ? 'Edit Article' : 'Write Article'} - Restraint Obsession" />
</jsp:include>

<div class="dashboard-container">
    <jsp:include page="/WEB-INF/views/common/sidebar.jsp" />

    <div class="dashboard-main">
        <div class="d-flex align-items-center justify-content-between mb-4">
            <div>
                <h2 class="fw-bold mb-1"><c:out value="${article != null ? 'Edit Article' : 'Create Awareness Article'}"/></h2>
                <p class="text-muted mb-0">Educate members and the public with evidence-based addiction knowledge.</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/articles" class="btn btn-outline-secondary btn-sm">
                <i class="bi bi-arrow-left me-1"></i> Back to Articles
            </a>
        </div>

        <div class="card card-custom p-4 p-md-5 bg-white">
            <form action="${pageContext.request.contextPath}/admin/article-save" method="post" class="needs-validation" novalidate>
                <input type="hidden" name="articleId" value="${article != null ? article.articleId : 0}">

                <div class="row g-3 mb-3">
                    <div class="col-md-8">
                        <label for="title" class="form-label fw-semibold">Article Title <span class="text-danger">*</span></label>
                        <input type="text" class="form-control" id="title" name="title" 
                               value="<c:out value='${article != null ? article.title : ""}'/>" placeholder="e.g., Understanding Addiction – Causes, Signs and Effects" required>
                        <div class="invalid-feedback">Title is required.</div>
                    </div>
                    <div class="col-md-4">
                        <label for="category" class="form-label fw-semibold">Category <span class="text-danger">*</span></label>
                        <select class="form-select" id="category" name="category" required>
                            <option value="" ${article == null || empty article.category ? 'selected' : ''} disabled>Select Category</option>
                            <option value="Addiction Education" ${article != null && article.category == 'Addiction Education' ? 'selected' : ''}>Addiction Education</option>
                            <option value="Mental Wellness" ${article != null && article.category == 'Mental Wellness' ? 'selected' : ''}>Mental Wellness</option>
                            <option value="Substance Education" ${article != null && article.category == 'Substance Education' ? 'selected' : ''}>Substance Education</option>
                            <option value="Family Support" ${article != null && article.category == 'Family Support' ? 'selected' : ''}>Family Support</option>
                            <option value="Digital Wellbeing" ${article != null && article.category == 'Digital Wellbeing' ? 'selected' : ''}>Digital Wellbeing</option>
                            <option value="Relapse Prevention" ${article != null && article.category == 'Relapse Prevention' ? 'selected' : ''}>Relapse Prevention</option>
                            <option value="Treatment & Rehabilitation" ${article != null && article.category == 'Treatment & Rehabilitation' ? 'selected' : ''}>Treatment &amp; Rehabilitation</option>
                            <option value="Healthy Lifestyle" ${article != null && article.category == 'Healthy Lifestyle' ? 'selected' : ''}>Healthy Lifestyle</option>
                            <option value="Community & Stigma" ${article != null && article.category == 'Community & Stigma' ? 'selected' : ''}>Community &amp; Stigma</option>
                        </select>
                        <div class="invalid-feedback">Please select a category.</div>
                    </div>
                </div>

                <div class="row g-3 mb-3">
                    <div class="col-md-6">
                        <label for="featuredImage" class="form-label fw-semibold">Featured Image Path / URL (Optional)</label>
                        <input type="text" class="form-control" id="featuredImage" name="featuredImage" 
                               value="<c:out value='${article != null ? article.featuredImage : ""}'/>" placeholder="e.g., assets/articles/article-01-understanding-addiction.jpg">
                    </div>
                    <div class="col-md-3">
                        <label for="readingTime" class="form-label fw-semibold">Reading Time</label>
                        <input type="text" class="form-control" id="readingTime" name="readingTime"
                               value="<c:out value='${article != null ? article.readingTime : ""}'/>" placeholder="e.g., 5 min read">
                    </div>
                    <div class="col-md-3">
                        <label for="status" class="form-label fw-semibold">Publication Status <span class="text-danger">*</span></label>
                        <select class="form-select" id="status" name="status" required>
                            <option value="" ${article == null || empty article.status ? 'selected' : ''} disabled>Select Status</option>
                            <option value="DRAFT" ${article != null && article.status == 'DRAFT' ? 'selected' : ''}>Draft (Save for review)</option>
                            <option value="PUBLISHED" ${article != null && article.status == 'PUBLISHED' ? 'selected' : ''}>Published (Live immediately)</option>
                            <option value="ARCHIVED" ${article != null && article.status == 'ARCHIVED' ? 'selected' : ''}>Archived (Hidden from public)</option>
                        </select>
                    </div>
                </div>

                <div class="mb-3">
                    <label for="tags" class="form-label fw-semibold">Tags (comma-separated)</label>
                    <input type="text" class="form-control" id="tags" name="tags"
                           value="<c:out value='${article != null ? article.tags : ""}'/>" placeholder="e.g., addiction awareness, mental health, prevention">
                </div>

                <div class="mb-3">
                    <label for="summary" class="form-label fw-semibold">Summary / Hook (1-2 sentences)</label>
                    <textarea class="form-control" id="summary" name="summary" rows="2" 
                              placeholder="Brief synopsis displayed on article cards..."><c:out value="${article != null ? article.summary : ''}"/></textarea>
                </div>

                <div class="mb-4">
                    <label for="content" class="form-label fw-semibold">Full Article Content <span class="text-danger">*</span></label>
                    <textarea class="form-control font-monospace" id="content" name="content" rows="12" 
                              placeholder="Write comprehensive article content. Paragraphs separated by blank lines will render cleanly." required><c:out value="${article != null ? article.content : ''}"/></textarea>
                    <div class="invalid-feedback">Content is required.</div>
                </div>

                <div class="d-flex justify-content-end gap-2">
                    <a href="${pageContext.request.contextPath}/admin/articles" class="btn btn-outline-secondary px-4">Cancel</a>
                    <button type="submit" class="btn btn-primary px-4">
                        <i class="bi bi-check-circle me-1"></i> Save &amp; Submit
                    </button>
                </div>
            </form>
        </div>
    </div>
</div>

<jsp:include page="/WEB-INF/views/common/footer.jsp" />
